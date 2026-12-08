package com.example.strikezone.engine

import com.example.strikezone.model.MapId
import com.example.strikezone.model.WorldBounds
import kotlin.math.PI
import kotlin.math.max
import kotlin.math.min

internal fun buildNuketownMap(): MapBuildResult {
    val b = MapStructureBuilder()
    val wb = WorldBounds(minX = -38f, maxX = 38f, minZ = -24f, maxZ = 24f)
    val pi = PI.toFloat()

    b.addBox(112f, 0.1f, 82f, 0f, -0.1f, 0f, MatTag.ASPHALT, false)
    b.addBox(23f, 0.05f, 50f, -27.5f, 0f, 0f, MatTag.GRASS, false)
    b.addBox(23f, 0.05f, 50f, 27.5f, 0f, 0f, MatTag.GRASS, false)
    b.addBox(1.1f, 0.07f, 48f, -16.2f, 0f, 0f, MatTag.CURB, false)
    b.addBox(1.1f, 0.07f, 48f, 16.2f, 0f, 0f, MatTag.CURB, false)
    var zRoad = -20
    while (zRoad <= 20) {
        b.addBox(0.28f, 0.02f, 2.2f, 0f, 0f, zRoad.toFloat(), MatTag.STRIPE_GOLD, false)
        zRoad += 4
    }

    b.createPerimeterWalls(wb, 6.2f, MatTag.BRICK)

    b.addSchoolBus(-3.35f, -2.25f, 0.22f)
    b.addMilitaryTruck(4.45f, 3.35f, -0.28f)
    b.addSportCar(-9.5f, 12.5f, 0.42f, blue = true)
    b.addSportCar(9.6f, -12.4f, -0.45f, blue = false)

    b.addBox(4.0f, 0.35f, 0.85f, 0f, 0f, -17.5f, MatTag.CURB)
    b.addBox(0.25f, 3.4f, 0.25f, -1.6f, 0f, -17.5f, MatTag.WOOD)
    b.addBox(0.25f, 3.4f, 0.25f, 1.6f, 0f, -17.5f, MatTag.WOOD)
    b.addBox(3.8f, 1.9f, 0.16f, 0f, 1.8f, -17.5f, MatTag.NUKETOWN_SIGN)

    b.addLightPole(-15.5f, -14.5f, pi * 0.5f)
    b.addLightPole(15.5f, 14.5f, -pi * 0.5f)
    b.addLightPole(-15.5f, 14.5f, pi * 0.5f)
    b.addLightPole(15.5f, -14.5f, -pi * 0.5f)

    // Tactical extraction attack chopper landed on the open south street pad
    b.addAttackChopper(0.5f, 18.2f, rotY = 1.48f, scale = 0.72f, collide = true, helipad = true)

    fun buildEnterableHouse(isBlue: Boolean) {
        val sign = if (isBlue) -1f else 1f
        val extMat = if (isBlue) MatTag.BLUE_STUCCO else MatTag.YELLOW_STUCCO
        val xInner = sign * 17f
        val xOuter = sign * 29f
        val xMid = sign * 23f
        val xMin = min(xInner, xOuter)
        val xMax = max(xInner, xOuter)

        b.addBox(12.2f, 0.08f, 18f, (xInner + xOuter) * 0.5f, 0f, 0f, MatTag.OAK_FLOOR, false)
        b.addBox(2.8f, 0.12f, 8f, xInner - sign * 1.4f, 0f, 0f, MatTag.CURB, false)
        b.addBox(12.4f, 0.24f, 18.2f, xMid, 0f, 0f, MatTag.CURB, false)

        b.addWallWithOpenings(
            'z', xInner, -9f, 9f, 0f, 3.25f, 0.42f,
            listOf(
                OpeningSpec(-6.4f, -3.2f, 1.0f, 2.4f),
                OpeningSpec(-1.6f, 1.6f, 0f, 2.55f),
                OpeningSpec(3.2f, 6.4f, 1.0f, 2.4f)
            ),
            extMat, MatTag.TRIM_WHITE, true
        )
        b.addWallWithOpenings(
            'z', xOuter, -9f, 9f, 0f, 3.25f, 0.42f,
            listOf(
                OpeningSpec(-1.7f, 1.7f, 0f, 2.55f),
                OpeningSpec(3.4f, 6.4f, 1.0f, 2.4f)
            ),
            extMat, MatTag.TRIM_WHITE, true
        )
        b.addWallWithOpenings(
            'x', -9f, xMin + 0.2f, xMax - 0.2f, 0f, 3.25f, 0.42f,
            if (isBlue) listOf(OpeningSpec(-24.5f, -21.5f, 0f, 2.55f))
            else listOf(OpeningSpec(21.5f, 24.5f, 1.0f, 2.4f)),
            extMat, MatTag.TRIM_WHITE, true
        )
        b.addWallWithOpenings(
            'x', 9f, xMin + 0.2f, xMax - 0.2f, 0f, 3.25f, 0.42f,
            if (isBlue) listOf(OpeningSpec(-24.5f, -21.5f, 1.0f, 2.4f))
            else listOf(OpeningSpec(21.5f, 24.5f, 0f, 2.55f)),
            extMat, MatTag.TRIM_WHITE, true
        )
        b.addWallWithOpenings(
            'z', xMid, -8.6f, 8.6f, 0f, 3.25f, 0.34f,
            listOf(
                OpeningSpec(-6.5f, -4.2f, 0f, 2.55f),
                OpeningSpec(-1.8f, 1.8f, 0f, 2.6f)
            ),
            MatTag.PLASTER, MatTag.DOOR_WOOD
        )

        b.addDetailedCrate(sign * 20f, 0f, -4.5f, 2.2f, 0.88f, 1.3f)
        b.addDetailedCrate(sign * 20.2f, 0f, 4.8f, 1.5f, 1.15f, 1.5f)
        b.addBox(2.0f, 0.95f, 1.2f, sign * 25.4f, 0f, -5.0f, MatTag.OAK_FLOOR)

        val stairWellZ0 = if (isBlue) 1.5f else -8.5f
        val stairWellZ1 = if (isBlue) 8.5f else -1.5f
        b.addBox(6.2f, 0.24f, 18.2f, (xInner + xMid) * 0.5f, 3.24f, 0f, MatTag.OAK_FLOOR)
        val slabCenterZ = if (isBlue) -3.75f else 3.75f
        b.addBox(6.0f, 0.24f, 10.5f, (xMid + xOuter) * 0.5f, 3.24f, slabCenterZ, MatTag.OAK_FLOOR)
        b.addBox(3.1f, 0.24f, 7.2f, sign * 24.5f, 3.24f, (stairWellZ0 + stairWellZ1) * 0.5f, MatTag.OAK_FLOOR)

        b.addRamp(
            2.4f, 3.48f, 6.8f,
            sign * 27.35f, 0f, (stairWellZ0 + stairWellZ1) * 0.5f,
            'z', if (isBlue) -1 else 1, MatTag.OAK_FLOOR, MatTag.WOOD
        )

        val extBalconyZ = if (isBlue) 10.6f else -10.6f
        val extStairZ = if (isBlue) 14.9f else -14.9f
        b.addBox(5.2f, 0.24f, 3.4f, xMid, 3.24f, extBalconyZ, MatTag.WOOD)
        b.addRamp(3.2f, 3.48f, 5.4f, xMid, 0f, extStairZ, 'z', if (isBlue) -1 else 1, MatTag.WOOD, MatTag.BRICK)
        b.addRailing('z', xMid - 2.5f, extBalconyZ - 1.6f, extBalconyZ + 1.6f, 3.48f, 0.95f, MatTag.TRIM_WHITE)
        b.addRailing('z', xMid + 2.5f, extBalconyZ - 1.6f, extBalconyZ + 1.6f, 3.48f, 0.95f, MatTag.TRIM_WHITE)

        val frontBalcX = xInner - sign * 1.45f
        b.addBox(2.9f, 0.24f, 11.4f, frontBalcX, 3.24f, 0f, MatTag.WOOD)
        b.addBox(0.22f, 3.24f, 0.22f, xInner - sign * 2.65f, 0f, -5.2f, MatTag.TRIM_WHITE)
        b.addBox(0.22f, 3.24f, 0.22f, xInner - sign * 2.65f, 0f, 5.2f, MatTag.TRIM_WHITE)
        b.addRailing('z', xInner - sign * 2.8f, -5.6f, 5.6f, 3.48f, 0.96f, MatTag.TRIM_WHITE)
        b.addRailing('x', -5.6f, min(xInner, frontBalcX - sign * 1.4f), max(xInner, frontBalcX - sign * 1.4f), 3.48f, 0.96f, MatTag.TRIM_WHITE)
        b.addRailing('x', 5.6f, min(xInner, frontBalcX - sign * 1.4f), max(xInner, frontBalcX - sign * 1.4f), 3.48f, 0.96f, MatTag.TRIM_WHITE)

        b.addWallWithOpenings(
            'z', xInner, -9f, 9f, 3.48f, 3.1f, 0.38f,
            listOf(
                OpeningSpec(-5.2f, -2.6f, 4.35f, 5.8f),
                OpeningSpec(-1.5f, 1.5f, 3.48f, 6.0f),
                OpeningSpec(2.6f, 5.2f, 4.35f, 5.8f)
            ),
            extMat, MatTag.TRIM_WHITE, true
        )
        b.addWallWithOpenings(
            'z', xOuter, -9f, 9f, 3.48f, 3.1f, 0.38f,
            listOf(OpeningSpec(-4.2f, -1.4f, 4.35f, 5.8f)),
            extMat, MatTag.TRIM_WHITE, true
        )
        b.addWallWithOpenings(
            'x', -9f, xMin + 0.2f, xMax - 0.2f, 3.48f, 3.1f, 0.38f,
            if (!isBlue) listOf(OpeningSpec(21.4f, 24.6f, 3.48f, 6.0f)) else emptyList(),
            extMat, MatTag.TRIM_WHITE
        )
        b.addWallWithOpenings(
            'x', 9f, xMin + 0.2f, xMax - 0.2f, 3.48f, 3.1f, 0.38f,
            if (isBlue) listOf(OpeningSpec(-24.6f, -21.4f, 3.48f, 6.0f)) else emptyList(),
            extMat, MatTag.TRIM_WHITE
        )

        b.addRotatedBox(7.4f, 0.24f, 19.6f, xMid - 3.1f, 7.6f, 0f, MatTag.ROOF, 0f, 0f, 0.34f)
        b.addRotatedBox(7.4f, 0.24f, 19.6f, xMid + 3.1f, 7.6f, 0f, MatTag.ROOF, 0f, 0f, -0.34f)
        b.addBox(12.6f, 0.24f, 18.6f, xMid, 6.55f, 0f, MatTag.TRIM_WHITE)
        for (gz in floatArrayOf(-8.85f, 8.85f)) {
            b.addRotatedBox(0.32f, 2.15f, 6.1f, xMid - 3.05f, 7.62f, gz, extMat, 0f, -pi * 0.5f, 0f, MapShape.WEDGE)
            b.addRotatedBox(0.32f, 2.15f, 6.1f, xMid + 3.05f, 7.62f, gz, extMat, 0f, pi * 0.5f, 0f, MapShape.WEDGE)
        }
        b.addBox(1.1f, 2.6f, 1.1f, xOuter - sign * 2.2f, 7.2f, -3.5f, MatTag.BRICK, false)
        b.addBox(1.3f, 0.16f, 1.3f, xOuter - sign * 2.2f, 9.8f, -3.5f, MatTag.CURB, false)
    }

    buildEnterableHouse(true)
    buildEnterableHouse(false)

    b.addDetailedCrate(-11.5f, 0f, -5.5f, 1.2f, 1.3f, 1.2f)
    b.addDetailedCrate(-11.5f, 0f, -4.1f, 1.2f, 1.3f, 1.2f)
    b.addDetailedCrate(11.5f, 0f, 5.5f, 1.2f, 1.3f, 1.2f)
    b.addDetailedCrate(11.5f, 0f, 4.1f, 1.2f, 1.3f, 1.2f)

    b.addJerseyBarrier(-7.2f, 0f, -8.5f, 2.8f, 'z')
    b.addJerseyBarrier(7.2f, 0f, 8.5f, 2.8f, 'z')

    b.addDetailedBarrel(-13.8f, 0f, 6.5f, MatTag.BARREL_RED)
    b.addDetailedBarrel(-14.6f, 0f, 7.3f, MatTag.BARREL_HAZARD)
    b.addDetailedBarrel(13.8f, 0f, -6.5f, MatTag.BARREL_BLUE)
    b.addDetailedBarrel(14.6f, 0f, -7.3f, MatTag.BARREL_RED)
    b.addDetailedBarrel(0.6f, 0f, 9.2f, MatTag.BARREL_HAZARD)
    b.addDetailedBarrel(-0.8f, 0f, -9.2f, MatTag.BARREL_RED)

    b.addBox(0.28f, 1.75f, 11f, -33.2f, 0f, -14.5f, MatTag.WOOD)
    b.addBox(0.28f, 1.75f, 11f, -33.2f, 0f, 14.5f, MatTag.WOOD)
    b.addBox(0.28f, 1.75f, 11f, 33.2f, 0f, -14.5f, MatTag.WOOD)
    b.addBox(0.28f, 1.75f, 11f, 33.2f, 0f, 14.5f, MatTag.WOOD)

    // Stacked supply wood pallets near house side crates and backyard fences
    b.addWoodPalletStack(-11.5f, 0f, -7.4f, count = 2, rotY = 0.12f)
    b.addWoodPalletStack(11.5f, 0f, 7.4f, count = 2, rotY = -0.14f)
    b.addWoodPalletStack(-30.8f, 0f, -6.8f, count = 3, rotY = 0.25f)
    b.addWoodPalletStack(30.8f, 0f, 6.8f, count = 3, rotY = -0.22f)
    b.addWoodPalletStack(-14.2f, 0f, 9.2f, count = 1, rotY = 0.42f)
    b.addWoodPalletStack(14.2f, 0f, -9.2f, count = 1, rotY = -0.38f)

    // After-rain street puddles & damp road gutters
    b.addPuddle(-9.2f, 0.4f, 3.7f, 2.6f, rotY = 0.25f, seed = 21.3f)
    b.addPuddle(9.0f, -0.8f, 3.6f, 2.5f, rotY = -0.34f, seed = 22.8f)
    b.addPuddle(-0.8f, -12.6f, 4.4f, 2.8f, rotY = 0.12f, seed = 24.1f)
    b.addPuddle(1.2f, 12.8f, 4.2f, 2.7f, rotY = -0.19f, seed = 25.6f)
    b.addPuddle(-27.5f, -5.2f, 3.2f, 2.3f, rotY = 0.48f, seed = 27.0f)
    b.addPuddle(27.2f, 5.4f, 3.3f, 2.2f, rotY = -0.42f, seed = 28.4f)
    b.addPuddle(-12.5f, -14.8f, 3.4f, 2.4f, rotY = 0.16f, seed = 29.9f, wetnessOnly = true)

    return MapBuildResult(
        mapId = MapId.NUKETOWN,
        boxes = b.boxes,
        cylinders = b.cylinders,
        props = b.props,
        puddles = b.puddles,
        colliders = b.colliders,
        blueSpawns = listOf(Vec3(-34f, 0f, -4f), Vec3(-34f, 0f, 4f), Vec3(-31f, 0f, -14f), Vec3(-31f, 0f, 14f)),
        redSpawns = listOf(Vec3(34f, 0f, 4f), Vec3(34f, 0f, -4f), Vec3(31f, 0f, 14f), Vec3(31f, 0f, -14f)),
        ffaSpawns = listOf(
            Vec3(-34f, 0f, -16f),
            Vec3(34f, 0f, 16f),
            Vec3(-34f, 0f, 16f),
            Vec3(34f, 0f, -16f),
            Vec3(0f, 0f, -20f),
            Vec3(-10.5f, 0f, 20.5f)
        ),
        waypoints = listOf(
            Vec3(0f, 0f, -13f),
            Vec3(0f, 0f, 13f),
            Vec3(-9f, 0f, 0f),
            Vec3(9f, 0f, 0f),
            Vec3(-19.5f, 0f, 0f),
            Vec3(-25f, 0f, -4f),
            Vec3(19.5f, 0f, 0f),
            Vec3(25f, 0f, 4f),
            Vec3(-23f, 3.48f, 10.6f),
            Vec3(-15.5f, 3.48f, 0f),
            Vec3(23f, 3.48f, -10.6f),
            Vec3(15.5f, 3.48f, 0f),
            Vec3(-13f, 0f, -15f),
            Vec3(13f, 0f, 15f)
        ),
        coverPoints = listOf(
            Vec3(-11.5f, 0f, -6.95f),
            Vec3(11.5f, 0f, 6.95f),
            Vec3(-6.2f, 0f, 5.8f),
            Vec3(6.2f, 0f, -5.8f),
            Vec3(-21.6f, 0f, -4.5f),
            Vec3(21.6f, 0f, 4.5f),
            Vec3(-15.5f, 3.48f, 3.2f),
            Vec3(15.5f, 3.48f, -3.2f)
        ),
        worldBounds = wb
    )
}
