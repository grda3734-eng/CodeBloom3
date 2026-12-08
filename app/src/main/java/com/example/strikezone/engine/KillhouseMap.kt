package com.example.strikezone.engine

import com.example.strikezone.model.MapId
import com.example.strikezone.model.WorldBounds
import kotlin.math.PI

internal fun buildKillhouseMap(): MapBuildResult {
    val b = MapStructureBuilder()
    val wb = WorldBounds(minX = -36f, maxX = 36f, minZ = -26f, maxZ = 26f)
    val pi = PI.toFloat()

    b.addBox(110f, 0.1f, 84f, 0f, -0.1f, 0f, MatTag.ASPHALT, false)
    b.createPerimeterWalls(wb, 6.2f, MatTag.CONCRETE_WALL)

    b.addBox(20.2f, 0.08f, 18.2f, 0f, 0f, 0f, MatTag.TILE, false)
    b.addWallWithOpenings('z', -10f, -9f, 9f, 0f, 3.2f, 0.38f, listOf(OpeningSpec(-6.5f, -3.5f, 0f, 2.5f), OpeningSpec(3.5f, 6.5f, 0f, 2.5f)), MatTag.WOOD, MatTag.STEEL)
    b.addWallWithOpenings('z', 10f, -9f, 9f, 0f, 3.2f, 0.38f, listOf(OpeningSpec(-6.5f, -3.5f, 0f, 2.5f), OpeningSpec(3.5f, 6.5f, 0f, 2.5f)), MatTag.WOOD, MatTag.STEEL)
    b.addWallWithOpenings('x', -9f, -10f, 10f, 0f, 3.2f, 0.38f, listOf(OpeningSpec(-2.2f, 2.2f, 0f, 2.5f), OpeningSpec(4.5f, 7.8f, 1.0f, 2.35f)), MatTag.CONCRETE_WALL, MatTag.HAZARD)
    b.addWallWithOpenings('x', 9f, -10f, 10f, 0f, 3.2f, 0.38f, listOf(OpeningSpec(-2.2f, 2.2f, 0f, 2.5f), OpeningSpec(-7.8f, -4.5f, 1.0f, 2.35f)), MatTag.CONCRETE_WALL, MatTag.HAZARD)
    b.addWallWithOpenings('x', 0f, -9.6f, 9.6f, 0f, 3.2f, 0.32f, listOf(OpeningSpec(-7.2f, -4.2f, 0f, 2.55f), OpeningSpec(4.2f, 7.2f, 0f, 2.55f)), MatTag.WOOD, MatTag.STEEL)
    b.addWallWithOpenings('z', 0f, -8.6f, 8.6f, 0f, 3.2f, 0.32f, listOf(OpeningSpec(-6.8f, -3.8f, 0f, 2.55f), OpeningSpec(3.8f, 6.8f, 0f, 2.55f)), MatTag.WOOD, MatTag.STEEL)

    b.addBox(20.4f, 0.24f, 6.6f, 0f, 3.0f, -5.8f, MatTag.TREADPLATE)
    b.addBox(20.4f, 0.24f, 6.6f, 0f, 3.0f, 5.8f, MatTag.TREADPLATE)
    b.addBox(6.6f, 0.24f, 5.2f, -6.8f, 3.0f, 0f, MatTag.TREADPLATE)
    b.addBox(6.6f, 0.24f, 5.2f, 6.8f, 3.0f, 0f, MatTag.TREADPLATE)
    b.addRamp(2.8f, 3.24f, 5.2f, 0f, 0f, -11.6f, 'z', 1, MatTag.TREADPLATE, MatTag.HAZARD)
    b.addRamp(2.8f, 3.24f, 5.2f, 0f, 0f, 11.6f, 'z', -1, MatTag.TREADPLATE, MatTag.HAZARD)

    b.addRailing('x', -9.0f, -10.0f, -1.6f, 3.24f, 0.96f, MatTag.HAZARD)
    b.addRailing('x', -9.0f, 1.6f, 10.0f, 3.24f, 0.96f, MatTag.HAZARD)
    b.addRailing('x', 9.0f, -10.0f, -1.6f, 3.24f, 0.96f, MatTag.HAZARD)
    b.addRailing('x', 9.0f, 1.6f, 10.0f, 3.24f, 0.96f, MatTag.HAZARD)
    b.addRailing('z', -10.0f, -9.0f, 9.0f, 3.24f, 0.96f, MatTag.HAZARD)
    b.addRailing('z', 10.0f, -9.0f, 9.0f, 3.24f, 0.96f, MatTag.HAZARD)

    b.addBox(6.5f, 0.28f, 6.5f, -24f, 2.82f, -13f, MatTag.TREADPLATE)
    b.addBox(0.4f, 3.0f, 0.4f, -27f, 0f, -16f, MatTag.CONCRETE_WALL)
    b.addBox(0.4f, 3.0f, 0.4f, -21f, 0f, -16f, MatTag.CONCRETE_WALL)
    b.addBox(0.4f, 3.0f, 0.4f, -27f, 0f, -10f, MatTag.CONCRETE_WALL)
    b.addBox(0.4f, 3.0f, 0.4f, -21f, 0f, -10f, MatTag.CONCRETE_WALL)
    b.addRamp(2.8f, 3.1f, 5.6f, -24f, 0f, -7.0f, 'z', -1, MatTag.TREADPLATE, MatTag.HAZARD)
    b.addRailing('x', -16.1f, -27.1f, -20.9f, 3.1f, 0.95f, MatTag.HAZARD)
    b.addRailing('z', -20.8f, -16.1f, -9.9f, 3.1f, 0.95f, MatTag.HAZARD)

    b.addBox(6.5f, 0.28f, 6.5f, 24f, 2.82f, 13f, MatTag.TREADPLATE)
    b.addBox(0.4f, 3.0f, 0.4f, 27f, 0f, 16f, MatTag.CONCRETE_WALL)
    b.addBox(0.4f, 3.0f, 0.4f, 21f, 0f, 16f, MatTag.CONCRETE_WALL)
    b.addBox(0.4f, 3.0f, 0.4f, 27f, 0f, 10f, MatTag.CONCRETE_WALL)
    b.addBox(0.4f, 3.0f, 0.4f, 21f, 0f, 10f, MatTag.CONCRETE_WALL)
    b.addRamp(2.8f, 3.1f, 5.6f, 24f, 0f, 7.0f, 'z', 1, MatTag.TREADPLATE, MatTag.HAZARD)
    b.addRailing('x', 16.1f, 20.9f, 27.1f, 3.1f, 0.95f, MatTag.HAZARD)
    b.addRailing('z', 20.8f, 9.9f, 16.1f, 3.1f, 0.95f, MatTag.HAZARD)

    b.addBox(0.35f, 2.5f, 7.5f, -18f, 0f, 10f, MatTag.WOOD)
    b.addBox(5.5f, 2.5f, 0.35f, -20.5f, 0f, 14f, MatTag.WOOD)
    b.addBox(0.35f, 2.5f, 7.5f, 18f, 0f, -10f, MatTag.WOOD)
    b.addBox(5.5f, 2.5f, 0.35f, 20.5f, 0f, -14f, MatTag.WOOD)

    for ((tx, tz) in listOf(-15f to 13f, 15f to -13f, -4.5f to -5.5f, 4.5f to 5.5f)) {
        b.addBox(0.65f, 1.55f, 0.08f, tx, 0f, tz, MatTag.TARGET_RED, false)
        b.addBox(0.85f, 0.14f, 0.45f, tx, 0f, tz, MatTag.WOOD, false)
    }

    b.addHumvee(-22f, 1.5f, 0.4f, false)
    b.addForklift(22f, -1.5f, -2.7f)
    b.addSandbagWall(-14f, 0f, -17f, 2.8f, 'x')
    b.addSandbagWall(14f, 0f, 17f, 2.8f, 'x')
    b.addJerseyBarrier(-12.5f, 0f, 0f, 3.2f, 'z')
    b.addJerseyBarrier(12.5f, 0f, 0f, 3.2f, 'z')
    b.addLightPole(-28f, 17f, -pi * 0.75f)
    b.addLightPole(28f, -17f, pi * 0.25f)
    b.addLightPole(-17.5f, -24.4f, 0f)
    b.addLightPole(17.5f, 24.4f, pi)
    b.addLightPole(-34.4f, 0f, pi * 0.5f)
    b.addLightPole(34.4f, 0f, -pi * 0.5f)

    // Tactical attack chopper parked on a painted LZ helipad in the open north training yard
    b.addAttackChopper(8.8f, -20.2f, rotY = -1.28f, scale = 0.68f, collide = true, helipad = true)

    b.addDetailedBarrel(-13.5f, 0f, -4.5f, MatTag.BARREL_HAZARD)
    b.addDetailedBarrel(-14.2f, 0f, -3.5f, MatTag.BARREL_RED)
    b.addDetailedBarrel(13.5f, 0f, 4.5f, MatTag.BARREL_HAZARD)
    b.addDetailedBarrel(14.2f, 0f, 3.5f, MatTag.BARREL_RED)
    b.addDetailedCrate(-16.5f, 0f, -16.8f, 1.25f, 1.15f, 1.25f)
    b.addDetailedCrate(16.5f, 0f, 16.8f, 1.25f, 1.15f, 1.25f)

    // Stacked training yard wooden pallets near forklift, walls, crates, and watchtowers
    b.addWoodPalletStack(24.2f, 0f, -3.2f, count = 3, rotY = -0.24f)
    b.addWoodPalletStack(-19.2f, 0f, 6.2f, count = 2, rotY = 0.14f)
    b.addWoodPalletStack(19.2f, 0f, -6.2f, count = 2, rotY = -0.14f)
    b.addWoodPalletStack(-18.4f, 0f, -16.8f, count = 2, rotY = 0.20f)
    b.addWoodPalletStack(18.4f, 0f, 16.8f, count = 2, rotY = -0.20f)
    b.addWoodPalletStack(-24.0f, 0f, -13.0f, count = 2, rotY = 0.32f)
    b.addWoodPalletStack(24.0f, 0f, 13.0f, count = 2, rotY = -0.32f)

    // Concrete drainage puddles in open training lanes
    b.addPuddle(-15.2f, 7.8f, 3.6f, 2.5f, rotY = 0.30f, seed = 41.2f)
    b.addPuddle(15.0f, -8.2f, 3.5f, 2.6f, rotY = -0.27f, seed = 42.9f)
    b.addPuddle(-14.2f, -13.8f, 3.9f, 2.7f, rotY = 0.55f, seed = 44.3f)
    b.addPuddle(14.0f, 14.0f, 3.8f, 2.5f, rotY = -0.48f, seed = 45.7f)
    b.addPuddle(-25.8f, 2.5f, 3.3f, 2.3f, rotY = 0.14f, seed = 47.1f)
    b.addPuddle(25.6f, -2.2f, 3.2f, 2.4f, rotY = -0.18f, seed = 48.6f, wetnessOnly = true)

    return MapBuildResult(
        mapId = MapId.KILLHOUSE,
        boxes = b.boxes,
        cylinders = b.cylinders,
        props = b.props,
        puddles = b.puddles,
        colliders = b.colliders,
        blueSpawns = listOf(Vec3(-32f, 0f, -6f), Vec3(-32f, 0f, 6f), Vec3(-29f, 0f, -19f), Vec3(-29f, 0f, 19f)),
        redSpawns = listOf(Vec3(32f, 0f, 6f), Vec3(32f, 0f, -6f), Vec3(29f, 0f, 19f), Vec3(29f, 0f, -19f)),
        ffaSpawns = listOf(
            Vec3(-32f, 0f, -20f),
            Vec3(32f, 0f, 20f),
            Vec3(-32f, 0f, 20f),
            Vec3(32f, 0f, -20f),
            Vec3(0f, 0f, -22f),
            Vec3(0f, 0f, 22f)
        ),
        waypoints = listOf(
            Vec3(-5f, 0f, -4.5f),
            Vec3(5f, 0f, -4.5f),
            Vec3(-5f, 0f, 4.5f),
            Vec3(5f, 0f, 4.5f),
            Vec3(0f, 3.24f, -6f),
            Vec3(0f, 3.24f, 6f),
            Vec3(-24f, 3.1f, -13f),
            Vec3(24f, 3.1f, 13f),
            Vec3(-15f, 0f, 8f),
            Vec3(15f, 0f, -8f),
            Vec3(-14f, 0f, -14f),
            Vec3(14f, 0f, 14f)
        ),
        coverPoints = listOf(
            Vec3(-4.5f, 0f, -5f),
            Vec3(4.5f, 0f, 5f),
            Vec3(-19.5f, 0f, 11.2f),
            Vec3(19.5f, 0f, -11.2f),
            Vec3(-14f, 0f, -18.3f),
            Vec3(14f, 0f, 18.3f),
            Vec3(-7f, 3.24f, 0f),
            Vec3(7f, 3.24f, 0f)
        ),
        worldBounds = wb
    )
}
