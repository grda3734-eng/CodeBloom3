package com.example.strikezone.engine

import com.example.strikezone.model.MapId
import com.example.strikezone.model.WorldBounds
import kotlin.math.PI
import kotlin.math.max
import kotlin.math.min

internal fun buildBazaarMap(): MapBuildResult {
    val b = MapStructureBuilder()
    val wb = WorldBounds(minX = -38f, maxX = 38f, minZ = -26f, maxZ = 26f)
    val pi = PI.toFloat()

    b.addBox(114f, 0.1f, 84f, 0f, -0.1f, 0f, MatTag.STONE_PAVING, false)
    b.createPerimeterWalls(wb, 6.4f, MatTag.SANDSTONE)

    b.addBox(5.2f, 0.72f, 5.2f, 0f, 0f, 0f, MatTag.SANDSTONE)
    b.addBox(4.4f, 0.12f, 4.4f, 0f, 0.64f, 0f, MatTag.WATER, false)
    b.addBox(1.8f, 2.2f, 1.8f, 0f, 0.72f, 0f, MatTag.TERRACOTTA)
    b.addBox(2.2f, 0.24f, 2.2f, 0f, 2.75f, 0f, MatTag.SANDSTONE, false)

    fun addStall(sx: Float, sz: Float, canopyMat: MatTag) {
        b.addBox(3.4f, 0.95f, 1.4f, sx, 0f, sz, MatTag.WOOD)
        b.addBox(0.16f, 3.1f, 0.16f, sx - 1.5f, 0f, sz - 0.6f, MatTag.WOOD)
        b.addBox(0.16f, 3.1f, 0.16f, sx + 1.5f, 0f, sz - 0.6f, MatTag.WOOD)
        b.addBox(0.16f, 3.1f, 0.16f, sx - 1.5f, 0f, sz + 0.6f, MatTag.WOOD)
        b.addBox(0.16f, 3.1f, 0.16f, sx + 1.5f, 0f, sz + 0.6f, MatTag.WOOD)
        b.addRotatedBox(4.0f, 0.14f, 2.5f, sx, 3.16f, sz, canopyMat, if (sz < 0f) 0.14f else -0.14f, 0f, 0f)
        b.addBox(0.75f, 0.35f, 0.65f, sx - 0.85f, 0.95f, sz, MatTag.WOOD_CRATE, false)
        b.addBox(0.65f, 0.32f, 0.65f, sx + 0.85f, 0.95f, sz, MatTag.TERRACOTTA, false)
    }

    addStall(-6.5f, -4.5f, MatTag.AWNING_RED)
    addStall(6.5f, 4.5f, MatTag.AWNING_BLUE)
    addStall(-6.5f, 4.5f, MatTag.AWNING_BLUE)
    addStall(6.5f, -4.5f, MatTag.AWNING_RED)

    fun buildKasbah(zSide: Float) {
        val zNear = zSide * 11.5f
        val zFar = zSide * 21.5f
        val zMid = zSide * 16.5f
        b.addBox(24.2f, 0.08f, 10.2f, 0f, 0f, zMid, MatTag.TILE, false)
        b.addWallWithOpenings(
            'x', zNear, -12f, 12f, 0f, 3.2f, 0.45f,
            listOf(
                OpeningSpec(-8.6f, -5.4f, 0f, 2.55f),
                OpeningSpec(-1.6f, 1.6f, 0f, 2.55f),
                OpeningSpec(5.4f, 8.6f, 0f, 2.55f)
            ),
            MatTag.SANDSTONE, MatTag.DOOR_WOOD
        )
        b.addWallWithOpenings(
            'x', zFar, -12f, 12f, 0f, 3.2f, 0.45f,
            listOf(
                OpeningSpec(-7.5f, -4.5f, 1.0f, 2.35f),
                OpeningSpec(-1.6f, 1.6f, 0f, 2.55f),
                OpeningSpec(4.5f, 7.5f, 1.0f, 2.35f)
            ),
            MatTag.SANDSTONE, MatTag.DOOR_WOOD
        )
        b.addWallWithOpenings('z', -12f, min(zNear, zFar), max(zNear, zFar), 0f, 3.2f, 0.45f, listOf(OpeningSpec(zMid - 1.6f, zMid + 1.6f, 0f, 2.55f)), MatTag.SANDSTONE, MatTag.DOOR_WOOD)
        b.addWallWithOpenings('z', 12f, min(zNear, zFar), max(zNear, zFar), 0f, 3.2f, 0.45f, listOf(OpeningSpec(zMid - 1.6f, zMid + 1.6f, 0f, 2.55f)), MatTag.SANDSTONE, MatTag.DOOR_WOOD)
        b.addWallWithOpenings('z', 0f, min(zNear, zFar) + 0.3f, max(zNear, zFar) - 0.3f, 0f, 3.2f, 0.34f, listOf(OpeningSpec(zMid - 1.6f, zMid + 1.6f, 0f, 2.55f)), MatTag.TERRACOTTA, MatTag.DOOR_WOOD)
        b.addDetailedCrate(-5.5f, 0f, zMid, 1.8f, 1.05f, 1.2f)
        b.addDetailedCrate(5.5f, 0f, zMid, 1.8f, 1.05f, 1.2f)

        b.addBox(24.4f, 0.24f, 10.4f, 0f, 2.96f, zMid, MatTag.SANDSTONE)
        b.addRamp(5.6f, 3.2f, 3.2f, -14.8f, 0f, zMid, 'x', 1, MatTag.SANDSTONE, MatTag.TERRACOTTA)
        b.addRamp(5.6f, 3.2f, 3.2f, 14.8f, 0f, zMid, 'x', -1, MatTag.SANDSTONE, MatTag.TERRACOTTA)
        b.addRailing('x', zNear - zSide * 0.2f, -11.6f, 11.6f, 3.2f, 0.96f, MatTag.TERRACOTTA)
        b.addRailing('x', zFar + zSide * 0.2f, -11.6f, 11.6f, 3.2f, 0.96f, MatTag.TERRACOTTA)
        b.addAcUnit(0f, 3.2f, zMid + zSide * 2.2f)
    }

    buildKasbah(-1f)
    buildKasbah(1f)

    fun addAlleyShop(xSign: Float) {
        val xC = xSign * 24.5f
        b.addBox(7.2f, 0.08f, 13.0f, xC, 0f, 0f, MatTag.TILE, false)
        b.addWallWithOpenings('z', xC - xSign * 3.5f, -6.5f, 6.5f, 0f, 3.2f, 0.4f, listOf(OpeningSpec(-1.6f, 1.6f, 0f, 2.55f)), MatTag.TERRACOTTA, MatTag.DOOR_WOOD)
        b.addWallWithOpenings('z', xC + xSign * 3.5f, -6.5f, 6.5f, 0f, 3.2f, 0.4f, listOf(OpeningSpec(-1.6f, 1.6f, 0f, 2.55f)), MatTag.TERRACOTTA, MatTag.DOOR_WOOD)
        b.addWallWithOpenings('x', -6.5f, xC - 3.3f, xC + 3.3f, 0f, 3.2f, 0.4f, listOf(OpeningSpec(xC - 1.5f, xC + 1.5f, 0f, 2.55f)), MatTag.SANDSTONE, MatTag.DOOR_WOOD)
        b.addWallWithOpenings('x', 6.5f, xC - 3.3f, xC + 3.3f, 0f, 3.2f, 0.4f, listOf(OpeningSpec(xC - 1.5f, xC + 1.5f, 0f, 2.55f)), MatTag.SANDSTONE, MatTag.DOOR_WOOD)
        b.addBox(7.4f, 0.24f, 13.2f, xC, 3.2f, 0f, MatTag.SANDSTONE)
        b.addBox(0.16f, 2.2f, 3.1f, xC - xSign * 3.7f, 0.8f, 4.1f, MatTag.METAL_SHUTTER, false)
        b.addDetailedCrate(xC, 0f, 2.5f, 1.5f, 1.0f, 1.5f)
    }

    addAlleyShop(-1f)
    addAlleyShop(1f)

    b.addHumvee(-14.5f, 5.2f, 0.6f, true)
    b.addMilitaryTruck(14.5f, -5.2f, -2.5f, MatTag.SANDSTONE)
    b.addSandbagWall(-17.5f, 0f, -6.5f, 2.8f, 'z')
    b.addSandbagWall(17.5f, 0f, 6.5f, 2.8f, 'z')
    b.addDetailedBarrel(-11.5f, 0f, -2.5f, MatTag.BARREL_HAZARD, woodBarrel = true)
    b.addDetailedBarrel(-12.2f, 0f, -1.6f, MatTag.BARREL_RED, woodBarrel = true)
    b.addDetailedBarrel(11.5f, 0f, 2.5f, MatTag.BARREL_HAZARD, woodBarrel = true)
    b.addDetailedBarrel(12.2f, 0f, 1.6f, MatTag.BARREL_RED, woodBarrel = true)
    b.addDetailedCrate(-2.5f, 0f, -7.2f, 1.5f, 1.2f, 1.5f)
    b.addDetailedCrate(2.5f, 0f, 7.2f, 1.5f, 1.2f, 1.5f)

    // Desert-tan attack chopper staged in the open north-west courtyard outpost
    b.addAttackChopper(-24.2f, -15.2f, rotY = 0.62f, scale = 0.68f, collide = true, helipad = true)

    // Market courtyard street lamps
    b.addLightPole(-10.5f, -9.8f, 0f)
    b.addLightPole(10.5f, 9.8f, pi)
    b.addLightPole(-10.5f, 9.8f, pi)
    b.addLightPole(10.5f, -9.8f, 0f)

    // Supply wood pallets beside stalls and alley shops
    b.addWoodPalletStack(-9.4f, 0f, -4.5f, count = 2, rotY = 0.16f)
    b.addWoodPalletStack(9.4f, 0f, 4.5f, count = 2, rotY = -0.16f)
    b.addWoodPalletStack(-20.0f, 0f, -4.2f, count = 2, rotY = 0.28f)
    b.addWoodPalletStack(20.0f, 0f, 4.2f, count = 2, rotY = -0.28f)
    b.addWoodPalletStack(-2.5f, 0f, -9.1f, count = 1, rotY = 0.08f)
    b.addWoodPalletStack(2.5f, 0f, 9.1f, count = 1, rotY = -0.08f)

    // Subtle courtyard & market stall water-drain puddles
    b.addPuddle(-4.2f, 0.8f, 2.7f, 1.9f, rotY = 0.36f, seed = 61.5f)
    b.addPuddle(4.0f, -1.2f, 2.5f, 1.8f, rotY = -0.44f, seed = 63.2f)
    b.addPuddle(-11.8f, -7.8f, 2.6f, 1.9f, rotY = 0.22f, seed = 64.8f)
    b.addPuddle(11.6f, 7.6f, 2.4f, 1.8f, rotY = -0.28f, seed = 66.1f, wetnessOnly = true)

    return MapBuildResult(
        mapId = MapId.BAZAAR,
        boxes = b.boxes,
        cylinders = b.cylinders,
        props = b.props,
        puddles = b.puddles,
        colliders = b.colliders,
        blueSpawns = listOf(Vec3(-34f, 0f, -8f), Vec3(-34f, 0f, 8f), Vec3(-32f, 0f, -18f), Vec3(-32f, 0f, 18f)),
        redSpawns = listOf(Vec3(34f, 0f, 8f), Vec3(34f, 0f, -8f), Vec3(32f, 0f, 18f), Vec3(32f, 0f, -18f)),
        ffaSpawns = listOf(
            Vec3(-34f, 0f, -19f),
            Vec3(34f, 0f, 19f),
            Vec3(-34f, 0f, 19f),
            Vec3(34f, 0f, -19f),
            Vec3(0f, 0f, -24f),
            Vec3(0f, 0f, 24f)
        ),
        waypoints = listOf(
            Vec3(-3.5f, 0f, 0f),
            Vec3(3.5f, 0f, 0f),
            Vec3(0f, 0f, -6f),
            Vec3(0f, 0f, 6f),
            Vec3(0f, 0f, -16.5f),
            Vec3(0f, 0f, 16.5f),
            Vec3(0f, 3.2f, -16.5f),
            Vec3(0f, 3.2f, 16.5f),
            Vec3(-24.5f, 0f, 0f),
            Vec3(24.5f, 0f, 0f),
            Vec3(-12f, 0f, -8f),
            Vec3(12f, 0f, 8f)
        ),
        coverPoints = listOf(
            Vec3(-6.5f, 0f, -6.5f),
            Vec3(6.5f, 0f, 6.5f),
            Vec3(-3.8f, 0f, 3.8f),
            Vec3(3.8f, 0f, -3.8f),
            Vec3(-24.5f, 0f, -1.2f),
            Vec3(24.5f, 0f, -1.2f),
            Vec3(-5f, 3.2f, -14f),
            Vec3(5f, 3.2f, 14f)
        ),
        worldBounds = wb
    )
}
