package com.example.strikezone.render

import kotlin.math.PI

private const val HALF_PI = (PI / 2.0).toFloat()
private const val PI_F = PI.toFloat()

object WeaponPartsFirearms {
    fun buildM4A1(): List<ModelPart> {
        val parts = ArrayList<ModelPart>(42)
        parts.add(modelPart(PrimitiveShape.CHAMFER_CUBE, PartMaterialRole.SKIN, 0.052f, 0.064f, 0.27f, 0f, 0.002f, 0.002f))
        parts.add(modelPart(PrimitiveShape.CYLINDER, PartMaterialRole.DARK_STEEL, 0.042f, 0.255f, 0.042f, 0f, 0.024f, -0.005f, rx = HALF_PI))
        parts.add(modelPart(PrimitiveShape.CHAMFER_CUBE, PartMaterialRole.CHROME_STEEL, 0.054f, 0.02f, 0.072f, 0.005f, 0.016f, -0.022f))
        parts.add(modelPart(PrimitiveShape.WEDGE, PartMaterialRole.DARK_STEEL, 0.018f, 0.022f, 0.028f, 0.028f, 0.022f, 0.032f, ry = -HALF_PI))
        parts.add(modelPart(PrimitiveShape.CYLINDER, PartMaterialRole.DARK_STEEL, 0.014f, 0.034f, 0.014f, 0.028f, 0.018f, 0.068f, rx = HALF_PI, ry = -0.35f))
        parts.add(modelPart(PrimitiveShape.CHAMFER_CUBE, PartMaterialRole.BRUSHED_STEEL, 0.006f, 0.008f, 0.024f, -0.028f, -0.008f, 0.068f, rx = 0.5f))
        parts.add(modelPart(PrimitiveShape.CHAMFER_CUBE, PartMaterialRole.DARK_STEEL, 0.026f, 0.008f, 0.44f, 0f, 0.042f, -0.105f))
        for (i in 0 until 12) {
            parts.add(modelPart(PrimitiveShape.CUBE, PartMaterialRole.BRUSHED_STEEL, 0.027f, 0.003f, 0.008f, 0f, 0.046f, 0.08f - i * 0.033f))
        }
        parts.add(modelPart(PrimitiveShape.CHAMFER_CUBE, PartMaterialRole.DARK_STEEL, 0.018f, 0.01f, 0.068f, 0f, 0.035f, -0.02f, group = PartAttachGroup.CHARGING))
        parts.add(modelPart(PrimitiveShape.CHAMFER_CUBE, PartMaterialRole.BRUSHED_STEEL, 0.056f, 0.013f, 0.018f, 0f, 0.035f, 0.012f, group = PartAttachGroup.CHARGING))
        parts.add(modelPart(PrimitiveShape.CHAMFER_CUBE, PartMaterialRole.SKIN, 0.054f, 0.056f, 0.25f, 0f, 0.01f, -0.255f))
        parts.add(modelPart(PrimitiveShape.CHAMFER_CUBE, PartMaterialRole.CARBON_FIBER, 0.012f, 0.024f, 0.18f, -0.029f, 0.01f, -0.255f))
        parts.add(modelPart(PrimitiveShape.CHAMFER_CUBE, PartMaterialRole.CARBON_FIBER, 0.012f, 0.024f, 0.18f, 0.029f, 0.01f, -0.255f))
        parts.add(modelPart(PrimitiveShape.CYLINDER, PartMaterialRole.DARK_STEEL, 0.038f, 0.018f, 0.038f, 0f, 0.01f, -0.39f, rx = HALF_PI))
        parts.add(modelPart(PrimitiveShape.CYLINDER, PartMaterialRole.DARK_STEEL, 0.024f, 0.3f, 0.024f, 0f, 0.01f, -0.5f, rx = HALF_PI))
        parts.add(modelPart(PrimitiveShape.CYLINDER, PartMaterialRole.CHROME_STEEL, 0.008f, 0.24f, 0.008f, 0f, 0.028f, -0.27f, rx = HALF_PI))
        parts.add(modelPart(PrimitiveShape.CYLINDER, PartMaterialRole.DARK_STEEL, 0.034f, 0.058f, 0.034f, 0f, 0.01f, -0.672f, rx = HALF_PI))
        parts.add(modelPart(PrimitiveShape.RING, PartMaterialRole.DARK_STEEL, 0.038f, 0.032f, 0.012f, 0f, -0.034f, 0.048f, ry = HALF_PI))
        parts.add(modelPart(PrimitiveShape.WEDGE, PartMaterialRole.BRUSHED_STEEL, 0.006f, 0.022f, 0.014f, 0f, -0.032f, 0.048f, rx = 0.25f))
        parts.add(modelPart(PrimitiveShape.CHAMFER_CUBE, PartMaterialRole.POLYMER, 0.032f, 0.072f, 0.046f, 0f, -0.052f, -0.24f, rx = 0.25f))
        parts.add(modelPart(PrimitiveShape.CHAMFER_CUBE, PartMaterialRole.POLYMER, 0.034f, 0.106f, 0.044f, 0f, -0.074f, 0.095f, rx = -0.32f))
        parts.add(modelPart(PrimitiveShape.CHAMFER_CUBE, PartMaterialRole.SKIN, 0.029f, 0.108f, 0.058f, 0f, -0.034f, 0f, group = PartAttachGroup.MAG, rx = 0.12f))
        parts.add(modelPart(PrimitiveShape.CHAMFER_CUBE, PartMaterialRole.SKIN, 0.029f, 0.086f, 0.056f, 0f, -0.108f, -0.016f, group = PartAttachGroup.MAG, rx = 0.28f))
        parts.add(modelPart(PrimitiveShape.CUBE, PartMaterialRole.BRASS_ROUND, 0.03f, 0.048f, 0.016f, 0f, -0.076f, -0.008f, group = PartAttachGroup.MAG, rx = 0.2f))
        parts.add(modelPart(PrimitiveShape.CHAMFER_CUBE, PartMaterialRole.DARK_STEEL, 0.033f, 0.015f, 0.068f, 0f, -0.145f, -0.027f, group = PartAttachGroup.MAG, rx = -0.18f))
        parts.add(modelPart(PrimitiveShape.CYLINDER, PartMaterialRole.DARK_STEEL, 0.038f, 0.19f, 0.038f, 0f, 0.008f, 0.21f, rx = HALF_PI))
        parts.add(modelPart(PrimitiveShape.CYLINDER, PartMaterialRole.BRUSHED_STEEL, 0.044f, 0.016f, 0.044f, 0f, 0.008f, 0.135f, rx = HALF_PI))
        parts.add(modelPart(PrimitiveShape.CHAMFER_CUBE, PartMaterialRole.SKIN, 0.048f, 0.088f, 0.155f, 0f, -0.018f, 0.292f))
        parts.add(modelPart(PrimitiveShape.CHAMFER_CUBE, PartMaterialRole.POLYMER, 0.05f, 0.106f, 0.026f, 0f, -0.028f, 0.376f))
        parts.add(modelPart(PrimitiveShape.CHAMFER_CUBE, PartMaterialRole.DARK_STEEL, 0.044f, 0.009f, 0.082f, 0f, 0.048f, -0.01f))
        parts.add(modelPart(PrimitiveShape.CHAMFER_CUBE, PartMaterialRole.DARK_STEEL, 0.005f, 0.042f, 0.074f, -0.021f, 0.073f, -0.01f))
        parts.add(modelPart(PrimitiveShape.CHAMFER_CUBE, PartMaterialRole.DARK_STEEL, 0.005f, 0.042f, 0.074f, 0.021f, 0.073f, -0.01f))
        parts.add(modelPart(PrimitiveShape.CHAMFER_CUBE, PartMaterialRole.DARK_STEEL, 0.047f, 0.005f, 0.074f, 0f, 0.094f, -0.01f))
        parts.add(modelPart(PrimitiveShape.QUAD, PartMaterialRole.OPTIC_COATED, 0.036f, 0.036f, 0.002f, 0f, 0.074f, -0.028f))
        parts.add(modelPart(PrimitiveShape.SPHERE, PartMaterialRole.RETICLE, 0.0036f, 0.0036f, 0.0036f, 0f, 0.074f, -0.01f, additive = true))
        return parts
    }

    fun buildAK47(): List<ModelPart> {
        val parts = ArrayList<ModelPart>(28)
        parts.add(modelPart(PrimitiveShape.CHAMFER_CUBE, PartMaterialRole.SKIN, 0.048f, 0.056f, 0.265f, 0f, 0.004f, 0f))
        parts.add(modelPart(PrimitiveShape.CYLINDER, PartMaterialRole.DARK_STEEL, 0.042f, 0.245f, 0.042f, 0f, 0.022f, 0f, rx = HALF_PI))
        parts.add(modelPart(PrimitiveShape.CHAMFER_CUBE, PartMaterialRole.CHROME_STEEL, 0.012f, 0.018f, 0.078f, 0.024f, 0.015f, -0.015f))
        parts.add(modelPart(PrimitiveShape.CYLINDER, PartMaterialRole.CHROME_STEEL, 0.014f, 0.028f, 0.014f, 0.032f, 0.016f, 0f, group = PartAttachGroup.CHARGING, rz = HALF_PI))
        parts.add(modelPart(PrimitiveShape.SPHERE, PartMaterialRole.CHROME_STEEL, 0.016f, 0.016f, 0.016f, 0.046f, 0.016f, 0f, group = PartAttachGroup.CHARGING))
        parts.add(modelPart(PrimitiveShape.CHAMFER_CUBE, PartMaterialRole.WALNUT, 0.046f, 0.042f, 0.185f, 0f, -0.002f, -0.235f))
        parts.add(modelPart(PrimitiveShape.CYLINDER, PartMaterialRole.WALNUT, 0.035f, 0.165f, 0.035f, 0f, 0.025f, -0.235f, rx = HALF_PI))
        parts.add(modelPart(PrimitiveShape.CYLINDER, PartMaterialRole.DARK_STEEL, 0.046f, 0.018f, 0.046f, 0f, 0.008f, -0.325f, rx = HALF_PI))
        parts.add(modelPart(PrimitiveShape.CYLINDER, PartMaterialRole.DARK_STEEL, 0.024f, 0.34f, 0.024f, 0f, 0.006f, -0.49f, rx = HALF_PI))
        parts.add(modelPart(PrimitiveShape.CYLINDER, PartMaterialRole.DARK_STEEL, 0.008f, 0.28f, 0.008f, 0f, -0.014f, -0.44f, rx = HALF_PI))
        parts.add(modelPart(PrimitiveShape.CYLINDER, PartMaterialRole.DARK_STEEL, 0.018f, 0.12f, 0.018f, 0f, 0.028f, -0.37f, rx = HALF_PI))
        parts.add(modelPart(PrimitiveShape.WEDGE, PartMaterialRole.DARK_STEEL, 0.016f, 0.034f, 0.024f, 0f, 0.026f, -0.58f))
        parts.add(modelPart(PrimitiveShape.CYLINDER, PartMaterialRole.DARK_STEEL, 0.03f, 0.044f, 0.03f, 0f, 0.006f, -0.665f, rx = HALF_PI))
        parts.add(modelPart(PrimitiveShape.RING, PartMaterialRole.DARK_STEEL, 0.036f, 0.032f, 0.012f, 0f, -0.032f, 0.048f, ry = HALF_PI))
        parts.add(modelPart(PrimitiveShape.WEDGE, PartMaterialRole.BRUSHED_STEEL, 0.006f, 0.022f, 0.014f, 0f, -0.03f, 0.048f, rx = 0.28f))
        parts.add(modelPart(PrimitiveShape.CHAMFER_CUBE, PartMaterialRole.WALNUT, 0.038f, 0.078f, 0.22f, 0f, -0.026f, 0.24f, rx = 0.16f))
        parts.add(modelPart(PrimitiveShape.CHAMFER_CUBE, PartMaterialRole.DARK_STEEL, 0.04f, 0.095f, 0.014f, 0f, -0.042f, 0.352f))
        parts.add(modelPart(PrimitiveShape.CHAMFER_CUBE, PartMaterialRole.POLYMER, 0.032f, 0.102f, 0.04f, 0f, -0.068f, 0.092f, rx = -0.3f))
        parts.add(modelPart(PrimitiveShape.CHAMFER_CUBE, PartMaterialRole.SKIN, 0.027f, 0.1f, 0.056f, 0f, -0.032f, 0f, group = PartAttachGroup.MAG, rx = 0.14f))
        parts.add(modelPart(PrimitiveShape.CHAMFER_CUBE, PartMaterialRole.SKIN, 0.027f, 0.096f, 0.054f, 0f, -0.108f, -0.028f, group = PartAttachGroup.MAG, rx = 0.42f))
        parts.add(modelPart(PrimitiveShape.CHAMFER_CUBE, PartMaterialRole.DARK_STEEL, 0.012f, 0.022f, 0.09f, -0.026f, 0.028f, 0.02f))
        parts.add(modelPart(PrimitiveShape.CHAMFER_CUBE, PartMaterialRole.DARK_STEEL, 0.042f, 0.008f, 0.068f, 0f, 0.047f, 0f))
        parts.add(modelPart(PrimitiveShape.CHAMFER_CUBE, PartMaterialRole.DARK_STEEL, 0.004f, 0.038f, 0.058f, -0.019f, 0.069f, -0.002f))
        parts.add(modelPart(PrimitiveShape.CHAMFER_CUBE, PartMaterialRole.DARK_STEEL, 0.004f, 0.038f, 0.058f, 0.019f, 0.069f, -0.002f))
        parts.add(modelPart(PrimitiveShape.CHAMFER_CUBE, PartMaterialRole.DARK_STEEL, 0.042f, 0.004f, 0.05f, 0f, 0.088f, -0.002f))
        parts.add(modelPart(PrimitiveShape.SPHERE, PartMaterialRole.RETICLE, 0.0036f, 0.0036f, 0.0036f, 0f, 0.068f, -0.006f, additive = true))
        return parts
    }

    fun buildAK47Mythic(): List<ModelPart> {
        val parts = ArrayList<ModelPart>(80)
        parts.add(modelPart(PrimitiveShape.CHAMFER_CUBE, PartMaterialRole.OBSIDIAN, 0.052f, 0.058f, 0.295f, 0f, 0.004f, 0f))
        parts.add(modelPart(PrimitiveShape.CHAMFER_CUBE, PartMaterialRole.TITANIUM, 0.009f, 0.028f, 0.53f, -0.024f, 0.028f, -0.145f))
        parts.add(modelPart(PrimitiveShape.CHAMFER_CUBE, PartMaterialRole.TITANIUM, 0.009f, 0.028f, 0.53f, 0.024f, 0.028f, -0.145f))
        parts.add(modelPart(PrimitiveShape.CHAMFER_CUBE, PartMaterialRole.VIOLET_PLASMA, 0.032f, 0.026f, 0.48f, 0f, 0.025f, -0.15f))
        parts.add(modelPart(PrimitiveShape.CHAMFER_CUBE, PartMaterialRole.VIOLET_PLASMA, 0.038f, 0.034f, 0.46f, 0f, 0.025f, -0.15f, additive = true))
        for (rib in 0 until 9) {
            val rz = 0.06f - rib * 0.054f
            parts.add(modelPart(PrimitiveShape.CHAMFER_CUBE, PartMaterialRole.CYAN_ENERGY, 0.042f, 0.015f, 0.015f, 0f, 0.026f, rz))
            parts.add(modelPart(PrimitiveShape.CHAMFER_CUBE, PartMaterialRole.CYAN_ENERGY, 0.048f, 0.02f, 0.019f, 0f, 0.026f, rz, additive = true))
        }
        for (fin in 0 until 3) {
            val fz = -0.14f - fin * 0.095f
            parts.add(modelPart(PrimitiveShape.WEDGE, PartMaterialRole.OBSIDIAN, 0.012f, 0.024f, 0.048f, -0.029f, 0.042f, fz, rx = 0.16f, rz = 0.36f))
            parts.add(modelPart(PrimitiveShape.WEDGE, PartMaterialRole.OBSIDIAN, 0.012f, 0.024f, 0.048f, 0.029f, 0.042f, fz, rx = 0.16f, rz = -0.36f))
            parts.add(modelPart(PrimitiveShape.CHAMFER_CUBE, PartMaterialRole.CYAN_ENERGY, 0.008f, 0.008f, 0.044f, -0.028f, 0.036f, fz, rz = 0.36f, additive = true))
            parts.add(modelPart(PrimitiveShape.CHAMFER_CUBE, PartMaterialRole.CYAN_ENERGY, 0.008f, 0.008f, 0.044f, 0.028f, 0.036f, fz, rz = -0.36f, additive = true))
        }
        parts.add(modelPart(PrimitiveShape.OCTAHEDRON, PartMaterialRole.CRYSTAL_CORE, 0.034f, 0.034f, 0.034f, 0.026f, 0.006f, -0.04f))
        parts.add(modelPart(PrimitiveShape.OCTAHEDRON, PartMaterialRole.CRYSTAL_CORE, 0.034f, 0.034f, 0.034f, -0.026f, 0.006f, -0.04f))
        parts.add(modelPart(PrimitiveShape.OCTAHEDRON, PartMaterialRole.CYAN_ENERGY, 0.046f, 0.046f, 0.046f, 0.026f, 0.006f, -0.04f, additive = true))
        parts.add(modelPart(PrimitiveShape.OCTAHEDRON, PartMaterialRole.CYAN_ENERGY, 0.046f, 0.046f, 0.046f, -0.026f, 0.006f, -0.04f, additive = true))
        parts.add(modelPart(PrimitiveShape.CYLINDER, PartMaterialRole.CYAN_ENERGY, 0.008f, 0.24f, 0.008f, -0.028f, -0.004f, -0.18f, rx = HALF_PI))
        parts.add(modelPart(PrimitiveShape.CYLINDER, PartMaterialRole.CYAN_ENERGY, 0.008f, 0.24f, 0.008f, 0.028f, -0.004f, -0.18f, rx = HALF_PI))
        parts.add(modelPart(PrimitiveShape.CYLINDER, PartMaterialRole.CYAN_ENERGY, 0.013f, 0.245f, 0.013f, -0.028f, -0.004f, -0.18f, rx = HALF_PI, additive = true))
        parts.add(modelPart(PrimitiveShape.CYLINDER, PartMaterialRole.CYAN_ENERGY, 0.013f, 0.245f, 0.013f, 0.028f, -0.004f, -0.18f, rx = HALF_PI, additive = true))
        parts.add(modelPart(PrimitiveShape.CHAMFER_CUBE, PartMaterialRole.TITANIUM, 0.026f, 0.011f, 0.014f, 0.032f, 0.015f, 0f, group = PartAttachGroup.CHARGING))
        parts.add(modelPart(PrimitiveShape.OCTAHEDRON, PartMaterialRole.CYAN_ENERGY, 0.016f, 0.018f, 0.018f, 0.049f, 0.015f, 0f, group = PartAttachGroup.CHARGING))
        parts.add(modelPart(PrimitiveShape.OCTAHEDRON, PartMaterialRole.CYAN_ENERGY, 0.024f, 0.026f, 0.026f, 0.049f, 0.015f, 0f, group = PartAttachGroup.CHARGING, additive = true))
        parts.add(modelPart(PrimitiveShape.CHAMFER_CUBE, PartMaterialRole.OBSIDIAN, 0.046f, 0.038f, 0.28f, 0f, -0.004f, -0.255f))
        parts.add(modelPart(PrimitiveShape.CHAMFER_CUBE, PartMaterialRole.CYAN_ENERGY, 0.022f, 0.007f, 0.25f, 0f, -0.024f, -0.255f))
        parts.add(modelPart(PrimitiveShape.CHAMFER_CUBE, PartMaterialRole.CYAN_ENERGY, 0.028f, 0.011f, 0.255f, 0f, -0.024f, -0.255f, additive = true))
        parts.add(modelPart(PrimitiveShape.CYLINDER, PartMaterialRole.TITANIUM, 0.024f, 0.37f, 0.024f, 0f, 0.005f, -0.52f, rx = HALF_PI))
        for (ringIdx in 0 until 3) {
            val rPosZ = -0.43f - ringIdx * 0.075f
            parts.add(modelPart(PrimitiveShape.RING, PartMaterialRole.CYAN_ENERGY, 0.044f, 0.044f, 0.012f, 0f, 0.005f, rPosZ))
            parts.add(modelPart(PrimitiveShape.RING, PartMaterialRole.VIOLET_PLASMA, 0.052f, 0.052f, 0.016f, 0f, 0.005f, rPosZ, additive = true))
        }
        parts.add(modelPart(PrimitiveShape.WEDGE, PartMaterialRole.TITANIUM, 0.032f, 0.034f, 0.09f, 0f, 0.024f, -0.64f, rx = -0.18f))
        parts.add(modelPart(PrimitiveShape.CHAMFER_CUBE, PartMaterialRole.MAGMA_TIP, 0.026f, 0.011f, 0.056f, 0f, 0.014f, -0.655f))
        parts.add(modelPart(PrimitiveShape.CHAMFER_CUBE, PartMaterialRole.MAGMA_TIP, 0.034f, 0.016f, 0.062f, 0f, 0.014f, -0.655f, additive = true))
        parts.add(modelPart(PrimitiveShape.CHAMFER_CUBE, PartMaterialRole.CYAN_ENERGY, 0.018f, 0.014f, 0.036f, 0f, 0.002f, -0.682f, additive = true))
        parts.add(modelPart(PrimitiveShape.RING, PartMaterialRole.TITANIUM, 0.036f, 0.032f, 0.012f, 0f, -0.032f, 0.048f, ry = HALF_PI))
        parts.add(modelPart(PrimitiveShape.CHAMFER_CUBE, PartMaterialRole.OBSIDIAN, 0.034f, 0.052f, 0.22f, 0f, -0.02f, 0.24f, rx = 0.14f))
        parts.add(modelPart(PrimitiveShape.CHAMFER_CUBE, PartMaterialRole.VIOLET_PLASMA, 0.016f, 0.024f, 0.165f, 0f, -0.016f, 0.24f))
        parts.add(modelPart(PrimitiveShape.CHAMFER_CUBE, PartMaterialRole.VIOLET_PLASMA, 0.022f, 0.03f, 0.17f, 0f, -0.016f, 0.24f, additive = true))
        parts.add(modelPart(PrimitiveShape.CHAMFER_CUBE, PartMaterialRole.TITANIUM, 0.038f, 0.105f, 0.018f, 0f, -0.044f, 0.355f))
        parts.add(modelPart(PrimitiveShape.CYLINDER, PartMaterialRole.TITANIUM, 0.01f, 0.21f, 0.01f, 0f, 0.024f, 0.24f, rx = HALF_PI))
        parts.add(modelPart(PrimitiveShape.CHAMFER_CUBE, PartMaterialRole.POLYMER, 0.032f, 0.1f, 0.04f, 0f, -0.068f, 0.095f, rx = -0.3f))
        parts.add(modelPart(PrimitiveShape.CHAMFER_CUBE, PartMaterialRole.CRYSTAL_MAG, 0.03f, 0.1f, 0.058f, 0f, -0.032f, 0f, group = PartAttachGroup.MAG, rx = 0.14f))
        parts.add(modelPart(PrimitiveShape.CHAMFER_CUBE, PartMaterialRole.CRYSTAL_MAG, 0.03f, 0.1f, 0.056f, 0f, -0.11f, -0.03f, group = PartAttachGroup.MAG, rx = 0.42f))
        parts.add(modelPart(PrimitiveShape.CHAMFER_CUBE, PartMaterialRole.CRYSTAL_CORE, 0.018f, 0.125f, 0.032f, 0f, -0.08f, -0.02f, group = PartAttachGroup.MAG, rx = 0.32f))
        parts.add(modelPart(PrimitiveShape.CHAMFER_CUBE, PartMaterialRole.CYAN_ENERGY, 0.024f, 0.13f, 0.038f, 0f, -0.08f, -0.02f, group = PartAttachGroup.MAG, rx = 0.32f, additive = true))
        for (c in 0 until 4) {
            parts.add(modelPart(PrimitiveShape.OCTAHEDRON, PartMaterialRole.CRYSTAL_MAG, 0.03f, 0.05f, 0.034f, 0f, -0.018f - c * 0.034f, -0.036f - c * 0.014f, group = PartAttachGroup.MAG, rx = 0.35f + c * 0.12f, ry = 0.4f * c, rz = 0.2f))
            parts.add(modelPart(PrimitiveShape.OCTAHEDRON, PartMaterialRole.VIOLET_PLASMA, 0.038f, 0.058f, 0.042f, 0f, -0.018f - c * 0.034f, -0.036f - c * 0.014f, group = PartAttachGroup.MAG, rx = 0.35f + c * 0.12f, ry = 0.4f * c, rz = 0.2f, additive = true))
        }
        parts.add(modelPart(PrimitiveShape.CHAMFER_CUBE, PartMaterialRole.TITANIUM, 0.034f, 0.016f, 0.068f, 0f, -0.16f, -0.062f, group = PartAttachGroup.MAG, rx = -0.35f))
        parts.add(modelPart(PrimitiveShape.CHAMFER_CUBE, PartMaterialRole.TITANIUM, 0.044f, 0.008f, 0.072f, 0f, 0.048f, 0f))
        parts.add(modelPart(PrimitiveShape.CHAMFER_CUBE, PartMaterialRole.OBSIDIAN, 0.0045f, 0.038f, 0.062f, -0.02f, 0.07f, -0.002f))
        parts.add(modelPart(PrimitiveShape.CHAMFER_CUBE, PartMaterialRole.OBSIDIAN, 0.0045f, 0.038f, 0.062f, 0.02f, 0.07f, -0.002f))
        parts.add(modelPart(PrimitiveShape.CHAMFER_CUBE, PartMaterialRole.CYAN_ENERGY, 0.003f, 0.003f, 0.058f, -0.0205f, 0.088f, -0.002f, additive = true))
        parts.add(modelPart(PrimitiveShape.CHAMFER_CUBE, PartMaterialRole.CYAN_ENERGY, 0.003f, 0.003f, 0.058f, 0.0205f, 0.088f, -0.002f, additive = true))
        parts.add(modelPart(PrimitiveShape.CHAMFER_CUBE, PartMaterialRole.TITANIUM, 0.045f, 0.0045f, 0.052f, 0f, 0.089f, -0.002f))
        parts.add(modelPart(PrimitiveShape.SPHERE, PartMaterialRole.RETICLE, 0.0036f, 0.0036f, 0.0036f, 0f, 0.069f, -0.006f, additive = true))
        return parts
    }

    fun buildP90(): List<ModelPart> {
        val parts = ArrayList<ModelPart>(25)
        parts.add(modelPart(PrimitiveShape.CHAMFER_CUBE, PartMaterialRole.SKIN, 0.054f, 0.095f, 0.44f, 0f, -0.008f, 0.015f))
        parts.add(modelPart(PrimitiveShape.WEDGE, PartMaterialRole.SKIN, 0.052f, 0.054f, 0.09f, 0f, 0.004f, -0.22f, ry = PI_F))
        parts.add(modelPart(PrimitiveShape.CHAMFER_CUBE, PartMaterialRole.POLYMER, 0.036f, 0.078f, 0.042f, 0f, -0.038f, 0.01f))
        parts.add(modelPart(PrimitiveShape.RING, PartMaterialRole.POLYMER, 0.034f, 0.032f, 0.014f, 0f, -0.032f, -0.048f, ry = HALF_PI))
        parts.add(modelPart(PrimitiveShape.CHAMFER_CUBE, PartMaterialRole.POLYMER, 0.056f, 0.095f, 0.022f, 0f, -0.012f, 0.225f))
        parts.add(modelPart(PrimitiveShape.CHAMFER_CUBE, PartMaterialRole.DARK_STEEL, 0.038f, 0.028f, 0.165f, 0f, 0.058f, -0.12f))
        parts.add(modelPart(PrimitiveShape.CYLINDER, PartMaterialRole.CHROME_STEEL, 0.012f, 0.024f, 0.012f, -0.028f, 0.032f, 0f, group = PartAttachGroup.CHARGING, rz = HALF_PI))
        parts.add(modelPart(PrimitiveShape.CHAMFER_CUBE, PartMaterialRole.AMBER_MAG, 0.046f, 0.026f, 0.24f, 0f, 0f, 0f, group = PartAttachGroup.MAG))
        for (r in 0 until 8) {
            parts.add(modelPart(PrimitiveShape.CYLINDER, PartMaterialRole.BRASS_ROUND, 0.008f, 0.032f, 0.008f, 0f, 0f, -0.085f + r * 0.022f, group = PartAttachGroup.MAG, rz = HALF_PI))
        }
        parts.add(modelPart(PrimitiveShape.CHAMFER_CUBE, PartMaterialRole.SKIN, 0.048f, 0.028f, 0.032f, 0f, 0.002f, 0.11f, group = PartAttachGroup.MAG))
        parts.add(modelPart(PrimitiveShape.CYLINDER, PartMaterialRole.DARK_STEEL, 0.042f, 0.165f, 0.042f, 0f, 0.026f, -0.35f, rx = HALF_PI))
        parts.add(modelPart(PrimitiveShape.CYLINDER, PartMaterialRole.BRUSHED_STEEL, 0.046f, 0.02f, 0.046f, 0f, 0.026f, -0.275f, rx = HALF_PI))
        parts.add(modelPart(PrimitiveShape.CHAMFER_CUBE, PartMaterialRole.DARK_STEEL, 0.036f, 0.007f, 0.054f, 0f, 0.078f, -0.12f))
        parts.add(modelPart(PrimitiveShape.CHAMFER_CUBE, PartMaterialRole.DARK_STEEL, 0.0038f, 0.03f, 0.036f, -0.0165f, 0.095f, -0.12f))
        parts.add(modelPart(PrimitiveShape.CHAMFER_CUBE, PartMaterialRole.DARK_STEEL, 0.0038f, 0.03f, 0.036f, 0.0165f, 0.095f, -0.12f))
        parts.add(modelPart(PrimitiveShape.CHAMFER_CUBE, PartMaterialRole.DARK_STEEL, 0.0368f, 0.0038f, 0.036f, 0f, 0.11f, -0.12f))
        parts.add(modelPart(PrimitiveShape.QUAD, PartMaterialRole.OPTIC_COATED, 0.028f, 0.026f, 0.002f, 0f, 0.095f, -0.132f))
        parts.add(modelPart(PrimitiveShape.SPHERE, PartMaterialRole.RETICLE, 0.0036f, 0.0036f, 0.0036f, 0f, 0.095f, -0.12f, additive = true))
        return parts
    }

    fun buildShotgun(): List<ModelPart> {
        val parts = ArrayList<ModelPart>(28)
        parts.add(modelPart(PrimitiveShape.CHAMFER_CUBE, PartMaterialRole.SKIN, 0.052f, 0.058f, 0.25f, 0f, 0.004f, 0f))
        parts.add(modelPart(PrimitiveShape.CHAMFER_CUBE, PartMaterialRole.CHROME_STEEL, 0.054f, 0.022f, 0.068f, 0.005f, 0.014f, -0.02f))
        parts.add(modelPart(PrimitiveShape.CYLINDER, PartMaterialRole.DARK_STEEL, 0.03f, 0.51f, 0.03f, 0f, 0.018f, -0.38f, rx = HALF_PI))
        parts.add(modelPart(PrimitiveShape.CYLINDER, PartMaterialRole.DARK_STEEL, 0.026f, 0.43f, 0.026f, 0f, -0.014f, -0.34f, rx = HALF_PI))
        parts.add(modelPart(PrimitiveShape.CHAMFER_CUBE, PartMaterialRole.BRUSHED_STEEL, 0.032f, 0.052f, 0.022f, 0f, 0.002f, -0.52f))
        parts.add(modelPart(PrimitiveShape.CYLINDER, PartMaterialRole.POLYMER, 0.05f, 0.165f, 0.05f, 0f, -0.015f, 0f, group = PartAttachGroup.CHARGING, rx = HALF_PI))
        for (rib in 0..4) {
            parts.add(modelPart(PrimitiveShape.CYLINDER, PartMaterialRole.DARK_STEEL, 0.053f, 0.008f, 0.053f, 0f, -0.015f, -0.05f + rib * 0.025f, group = PartAttachGroup.CHARGING, rx = HALF_PI))
        }
        parts.add(modelPart(PrimitiveShape.RING, PartMaterialRole.DARK_STEEL, 0.036f, 0.03f, 0.012f, 0f, -0.032f, 0.055f, ry = HALF_PI))
        parts.add(modelPart(PrimitiveShape.CHAMFER_CUBE, PartMaterialRole.SKIN, 0.042f, 0.072f, 0.24f, 0f, -0.035f, 0.25f, rx = 0.25f))
        parts.add(modelPart(PrimitiveShape.CHAMFER_CUBE, PartMaterialRole.POLYMER, 0.044f, 0.088f, 0.03f, 0f, -0.068f, 0.37f))
        parts.add(modelPart(PrimitiveShape.CHAMFER_CUBE, PartMaterialRole.POLYMER, 0.034f, 0.095f, 0.042f, 0f, -0.065f, 0.1f, rx = -0.3f))
        parts.add(modelPart(PrimitiveShape.CHAMFER_CUBE, PartMaterialRole.DARK_STEEL, 0.024f, 0.006f, 0.16f, 0f, 0.038f, 0.01f))
        parts.add(modelPart(PrimitiveShape.RING, PartMaterialRole.DARK_STEEL, 0.028f, 0.028f, 0.009f, 0f, 0.054f, 0.06f))
        parts.add(modelPart(PrimitiveShape.SPHERE, PartMaterialRole.RETICLE, 0.0055f, 0.0055f, 0.0055f, 0f, 0.049f, -0.59f, additive = true))
        for (s in 0 until 4) {
            parts.add(modelPart(PrimitiveShape.CYLINDER, PartMaterialRole.SHELL_RED, 0.018f, 0.052f, 0.018f, 0f, 0f, -0.035f + s * 0.023f, group = PartAttachGroup.MAG))
            parts.add(modelPart(PrimitiveShape.CYLINDER, PartMaterialRole.BRASS_ROUND, 0.019f, 0.016f, 0.019f, 0f, -0.022f, -0.035f + s * 0.023f, group = PartAttachGroup.MAG))
        }
        return parts
    }

    fun buildAWP(): List<ModelPart> {
        val parts = ArrayList<ModelPart>(30)
        parts.add(modelPart(PrimitiveShape.CHAMFER_CUBE, PartMaterialRole.SKIN, 0.052f, 0.054f, 0.39f, 0f, -0.008f, 0.04f))
        parts.add(modelPart(PrimitiveShape.CYLINDER, PartMaterialRole.DARK_STEEL, 0.048f, 0.265f, 0.048f, 0f, 0.026f, 0f, rx = HALF_PI))
        parts.add(modelPart(PrimitiveShape.CHAMFER_CUBE, PartMaterialRole.CHROME_STEEL, 0.02f, 0.016f, 0.088f, 0.017f, 0.03f, -0.01f))
        parts.add(modelPart(PrimitiveShape.CYLINDER, PartMaterialRole.CHROME_STEEL, 0.012f, 0.052f, 0.012f, 0.032f, 0.02f, 0f, group = PartAttachGroup.CHARGING, rz = 1.2f))
        parts.add(modelPart(PrimitiveShape.SPHERE, PartMaterialRole.DARK_STEEL, 0.028f, 0.028f, 0.028f, 0.054f, 0.008f, 0.005f, group = PartAttachGroup.CHARGING))
        parts.add(modelPart(PrimitiveShape.CYLINDER, PartMaterialRole.DARK_STEEL, 0.032f, 0.56f, 0.032f, 0f, 0.024f, -0.43f, rx = HALF_PI))
        parts.add(modelPart(PrimitiveShape.CHAMFER_CUBE, PartMaterialRole.DARK_STEEL, 0.046f, 0.038f, 0.082f, 0f, 0.024f, -0.75f))
        parts.add(modelPart(PrimitiveShape.CUBE, PartMaterialRole.BRUSHED_STEEL, 0.048f, 0.014f, 0.012f, 0f, 0.024f, -0.73f))
        parts.add(modelPart(PrimitiveShape.CUBE, PartMaterialRole.BRUSHED_STEEL, 0.048f, 0.014f, 0.012f, 0f, 0.024f, -0.76f))
        parts.add(modelPart(PrimitiveShape.CYLINDER, PartMaterialRole.DARK_STEEL, 0.018f, 0.16f, 0.018f, -0.028f, -0.036f, -0.34f, rx = HALF_PI))
        parts.add(modelPart(PrimitiveShape.CYLINDER, PartMaterialRole.DARK_STEEL, 0.018f, 0.16f, 0.018f, 0.028f, -0.036f, -0.34f, rx = HALF_PI))
        parts.add(modelPart(PrimitiveShape.CYLINDER, PartMaterialRole.POLYMER, 0.026f, 0.024f, 0.026f, -0.028f, -0.036f, -0.42f, rx = HALF_PI))
        parts.add(modelPart(PrimitiveShape.CYLINDER, PartMaterialRole.POLYMER, 0.026f, 0.024f, 0.026f, 0.028f, -0.036f, -0.42f, rx = HALF_PI))
        parts.add(modelPart(PrimitiveShape.RING, PartMaterialRole.DARK_STEEL, 0.038f, 0.032f, 0.012f, 0f, -0.038f, 0.085f, ry = HALF_PI))
        parts.add(modelPart(PrimitiveShape.CHAMFER_CUBE, PartMaterialRole.SKIN, 0.046f, 0.068f, 0.24f, 0f, -0.018f, 0.29f))
        parts.add(modelPart(PrimitiveShape.CHAMFER_CUBE, PartMaterialRole.POLYMER, 0.042f, 0.028f, 0.105f, 0f, 0.028f, 0.28f))
        parts.add(modelPart(PrimitiveShape.CHAMFER_CUBE, PartMaterialRole.POLYMER, 0.048f, 0.105f, 0.024f, 0f, -0.024f, 0.415f))
        parts.add(modelPart(PrimitiveShape.CHAMFER_CUBE, PartMaterialRole.POLYMER, 0.034f, 0.1f, 0.042f, 0f, -0.065f, 0.13f, rx = -0.22f))
        parts.add(modelPart(PrimitiveShape.CHAMFER_CUBE, PartMaterialRole.DARK_STEEL, 0.036f, 0.082f, 0.074f, 0f, -0.02f, 0f, group = PartAttachGroup.MAG))
        parts.add(modelPart(PrimitiveShape.CHAMFER_CUBE, PartMaterialRole.DARK_STEEL, 0.024f, 0.008f, 0.185f, 0f, 0.056f, -0.01f))
        parts.add(modelPart(PrimitiveShape.RING, PartMaterialRole.DARK_STEEL, 0.056f, 0.056f, 0.022f, 0f, 0.086f, 0.05f))
        parts.add(modelPart(PrimitiveShape.RING, PartMaterialRole.DARK_STEEL, 0.056f, 0.056f, 0.022f, 0f, 0.086f, -0.07f))
        parts.add(modelPart(PrimitiveShape.CYLINDER, PartMaterialRole.DARK_STEEL, 0.038f, 0.26f, 0.038f, 0f, 0.086f, -0.01f, rx = HALF_PI))
        parts.add(modelPart(PrimitiveShape.CYLINDER, PartMaterialRole.BRUSHED_STEEL, 0.022f, 0.02f, 0.022f, 0f, 0.112f, -0.01f))
        parts.add(modelPart(PrimitiveShape.CYLINDER, PartMaterialRole.BRUSHED_STEEL, 0.02f, 0.02f, 0.02f, 0.024f, 0.086f, -0.01f, rz = HALF_PI))
        parts.add(modelPart(PrimitiveShape.CYLINDER, PartMaterialRole.DARK_STEEL, 0.064f, 0.09f, 0.064f, 0f, 0.086f, -0.19f, rx = HALF_PI))
        parts.add(modelPart(PrimitiveShape.CYLINDER, PartMaterialRole.OPTIC_COATED, 0.048f, 0.004f, 0.048f, 0f, 0.086f, 0.131f, rx = HALF_PI))
        parts.add(modelPart(PrimitiveShape.CYLINDER, PartMaterialRole.OPTIC_COATED, 0.056f, 0.004f, 0.056f, 0f, 0.086f, -0.236f, rx = HALF_PI))
        return parts
    }

    fun buildDeagle(): List<ModelPart> {
        val parts = ArrayList<ModelPart>(16)
        parts.add(modelPart(PrimitiveShape.CHAMFER_CUBE, PartMaterialRole.DARK_STEEL, 0.038f, 0.028f, 0.24f, 0f, 0f, -0.035f))
        parts.add(modelPart(PrimitiveShape.RING, PartMaterialRole.DARK_STEEL, 0.032f, 0.026f, 0.012f, 0f, -0.028f, 0.006f, ry = HALF_PI))
        parts.add(modelPart(PrimitiveShape.CHAMFER_CUBE, PartMaterialRole.SKIN, 0.036f, 0.032f, 0.22f, 0f, 0.028f, -0.04f, group = PartAttachGroup.CHARGING))
        parts.add(modelPart(PrimitiveShape.WEDGE, PartMaterialRole.SKIN, 0.034f, 0.026f, 0.045f, 0f, 0.026f, -0.155f, group = PartAttachGroup.CHARGING, ry = PI_F))
        parts.add(modelPart(PrimitiveShape.CYLINDER, PartMaterialRole.CHROME_STEEL, 0.021f, 0.105f, 0.021f, 0f, 0.034f, -0.03f, group = PartAttachGroup.CHARGING, rx = HALF_PI))
        parts.add(modelPart(PrimitiveShape.CHAMFER_CUBE, PartMaterialRole.DARK_STEEL, 0.007f, 0.011f, 0.014f, -0.0085f, 0.052f, 0.054f, group = PartAttachGroup.CHARGING))
        parts.add(modelPart(PrimitiveShape.CHAMFER_CUBE, PartMaterialRole.DARK_STEEL, 0.007f, 0.011f, 0.014f, 0.0085f, 0.052f, 0.054f, group = PartAttachGroup.CHARGING))
        parts.add(modelPart(PrimitiveShape.SPHERE, PartMaterialRole.RETICLE, 0.0028f, 0.0028f, 0.0028f, -0.0085f, 0.053f, 0.062f, group = PartAttachGroup.CHARGING, additive = true))
        parts.add(modelPart(PrimitiveShape.SPHERE, PartMaterialRole.RETICLE, 0.0028f, 0.0028f, 0.0028f, 0.0085f, 0.053f, 0.062f, group = PartAttachGroup.CHARGING, additive = true))
        parts.add(modelPart(PrimitiveShape.CHAMFER_CUBE, PartMaterialRole.DARK_STEEL, 0.0045f, 0.011f, 0.012f, 0f, 0.05f, -0.14f, group = PartAttachGroup.CHARGING))
        parts.add(modelPart(PrimitiveShape.SPHERE, PartMaterialRole.RETICLE, 0.0036f, 0.0036f, 0.0036f, 0f, 0.052f, -0.133f, group = PartAttachGroup.CHARGING, additive = true))
        parts.add(modelPart(PrimitiveShape.CHAMFER_CUBE, PartMaterialRole.POLYMER, 0.036f, 0.11f, 0.05f, 0f, -0.062f, 0.044f, rx = -0.26f))
        parts.add(modelPart(PrimitiveShape.CHAMFER_CUBE, PartMaterialRole.CHROME_STEEL, 0.022f, 0.11f, 0.04f, 0f, 0f, 0f, group = PartAttachGroup.MAG))
        parts.add(modelPart(PrimitiveShape.CHAMFER_CUBE, PartMaterialRole.POLYMER, 0.034f, 0.014f, 0.048f, 0f, -0.062f, 0.008f, group = PartAttachGroup.MAG))
        return parts
    }

    fun buildMP5(): List<ModelPart> {
        val parts = ArrayList<ModelPart>(22)
        parts.add(modelPart(PrimitiveShape.CHAMFER_CUBE, PartMaterialRole.SKIN, 0.046f, 0.052f, 0.25f, 0f, 0.004f, -0.01f))
        parts.add(modelPart(PrimitiveShape.CHAMFER_CUBE, PartMaterialRole.CHROME_STEEL, 0.05f, 0.018f, 0.052f, 0.005f, 0.012f, -0.02f))
        parts.add(modelPart(PrimitiveShape.CYLINDER, PartMaterialRole.DARK_STEEL, 0.03f, 0.25f, 0.03f, 0f, 0.034f, -0.11f, rx = HALF_PI))
        parts.add(modelPart(PrimitiveShape.CYLINDER, PartMaterialRole.POLYMER, 0.013f, 0.026f, 0.013f, -0.034f, 0.042f, 0f, group = PartAttachGroup.CHARGING, rz = HALF_PI))
        parts.add(modelPart(PrimitiveShape.CHAMFER_CUBE, PartMaterialRole.POLYMER, 0.048f, 0.046f, 0.165f, 0f, 0.002f, -0.19f))
        parts.add(modelPart(PrimitiveShape.CYLINDER, PartMaterialRole.DARK_STEEL, 0.042f, 0.19f, 0.042f, 0f, 0.008f, -0.35f, rx = HALF_PI))
        parts.add(modelPart(PrimitiveShape.CYLINDER, PartMaterialRole.BRUSHED_STEEL, 0.045f, 0.018f, 0.045f, 0f, 0.008f, -0.27f, rx = HALF_PI))
        parts.add(modelPart(PrimitiveShape.RING, PartMaterialRole.POLYMER, 0.032f, 0.028f, 0.012f, 0f, -0.03f, 0.032f, ry = HALF_PI))
        parts.add(modelPart(PrimitiveShape.CHAMFER_CUBE, PartMaterialRole.POLYMER, 0.034f, 0.098f, 0.04f, 0f, -0.066f, 0.072f, rx = -0.25f))
        parts.add(modelPart(PrimitiveShape.CHAMFER_CUBE, PartMaterialRole.DARK_STEEL, 0.007f, 0.011f, 0.18f, -0.023f, 0.006f, 0.18f))
        parts.add(modelPart(PrimitiveShape.CHAMFER_CUBE, PartMaterialRole.DARK_STEEL, 0.007f, 0.011f, 0.18f, 0.023f, 0.006f, 0.18f))
        parts.add(modelPart(PrimitiveShape.CHAMFER_CUBE, PartMaterialRole.SKIN, 0.042f, 0.092f, 0.024f, 0f, -0.01f, 0.27f))
        parts.add(modelPart(PrimitiveShape.CHAMFER_CUBE, PartMaterialRole.SKIN, 0.024f, 0.095f, 0.04f, 0f, -0.02f, 0f, group = PartAttachGroup.MAG, rx = 0.15f))
        parts.add(modelPart(PrimitiveShape.CHAMFER_CUBE, PartMaterialRole.SKIN, 0.024f, 0.09f, 0.038f, 0f, -0.1f, -0.026f, group = PartAttachGroup.MAG, rx = 0.36f))
        parts.add(modelPart(PrimitiveShape.CHAMFER_CUBE, PartMaterialRole.DARK_STEEL, 0.022f, 0.008f, 0.07f, 0f, 0.054f, 0.005f))
        parts.add(modelPart(PrimitiveShape.CHAMFER_CUBE, PartMaterialRole.DARK_STEEL, 0.004f, 0.034f, 0.052f, -0.018f, 0.074f, 0f))
        parts.add(modelPart(PrimitiveShape.CHAMFER_CUBE, PartMaterialRole.DARK_STEEL, 0.004f, 0.034f, 0.052f, 0.018f, 0.074f, 0f))
        parts.add(modelPart(PrimitiveShape.CHAMFER_CUBE, PartMaterialRole.DARK_STEEL, 0.04f, 0.004f, 0.052f, 0f, 0.092f, 0f))
        parts.add(modelPart(PrimitiveShape.QUAD, PartMaterialRole.OPTIC_COATED, 0.03f, 0.03f, 0.002f, 0f, 0.074f, -0.018f))
        parts.add(modelPart(PrimitiveShape.SPHERE, PartMaterialRole.RETICLE, 0.0036f, 0.0036f, 0.0036f, 0f, 0.074f, -0.002f, additive = true))
        return parts
    }
}
