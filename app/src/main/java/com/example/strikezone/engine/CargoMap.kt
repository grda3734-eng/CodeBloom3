package com.example.strikezone.engine

import com.example.strikezone.model.MapId
import com.example.strikezone.model.WorldBounds
import kotlin.math.PI

internal fun buildCargoMap(): MapBuildResult {
    val b = MapStructureBuilder()
    val wb = WorldBounds(minX = -40f, maxX = 40f, minZ = -26f, maxZ = 26f)
    val pi = PI.toFloat()

    b.addBox(118f, 0.1f, 86f, 0f, -0.1f, 0f, MatTag.DOCK_CONCRETE, false)
    b.addBox(240f, 0.1f, 120f, 0f, -0.45f, -88f, MatTag.WATER, false)

    b.addBox(46f, 5.4f, 13f, 0f, -0.4f, -36.5f, MatTag.STEEL, false)
    b.addBox(47f, 0.45f, 13.4f, 0f, 4.95f, -36.5f, MatTag.STRIPE_GOLD, false)
    b.addCargoContainer(-14f, 5.0f, -36.5f, 'x', MapPropKind.CONTAINER_BLUE, collide = false, length = 12f, height = 4.1f, width = 8f)
    b.addCargoContainer(-14f, 9.1f, -36.5f, 'x', MapPropKind.CONTAINER_GREEN, collide = false, length = 12f, height = 4.1f, width = 8f)
    b.addCargoContainer(12f, 5.0f, -36.5f, 'x', MapPropKind.CONTAINER_RED, collide = false, length = 10f, height = 4.0f, width = 6f)
    b.addBox(1.5f, 16f, 1.5f, -18f, 0f, -28.5f, MatTag.CONTAINER_YELLOW, false)
    b.addBox(1.5f, 16f, 1.5f, 18f, 0f, -28.5f, MatTag.CONTAINER_YELLOW, false)
    b.addBox(42f, 1.8f, 2.2f, 0f, 15.2f, -28.5f, MatTag.CONTAINER_YELLOW, false)
    b.addBox(4.2f, 2.4f, 3.4f, 4f, 12.8f, -28.5f, MatTag.GLASS_DARK, false)
    // Attack chopper staged on the open cargo ship helipad overlooking the harbor
    b.addAttackChopper(-0.5f, -36.5f, rotY = 0.52f, y = 5.4f, scale = 0.88f, collide = false, helipad = true)

    b.createPerimeterWalls(wb, 6.2f, MatTag.STEEL)

    fun addWalkThroughContainer(cx: Float, cy: Float, cz: Float, length: Float, axis: Char, mat: MatTag) {
        val w = 3.0f
        val h = 3.05f
        val t = 0.18f
        if (axis == 'z') {
            b.addBox(t, h, length, cx - w * 0.5f, cy, cz, mat)
            b.addBox(t, h, length, cx + w * 0.5f, cy, cz, mat)
            b.addBox(w + 0.15f, 0.22f, length, cx, cy + h - 0.22f, cz, mat)
            b.addBox(w - 0.2f, 0.08f, length, cx, cy, cz, MatTag.TREADPLATE, false)
            b.addBox(0.24f, h, 0.24f, cx - w * 0.5f, cy, cz - length * 0.5f, MatTag.STEEL, false)
            b.addBox(0.24f, h, 0.24f, cx + w * 0.5f, cy, cz - length * 0.5f, MatTag.STEEL, false)
            b.addBox(0.24f, h, 0.24f, cx - w * 0.5f, cy, cz + length * 0.5f, MatTag.STEEL, false)
            b.addBox(0.24f, h, 0.24f, cx + w * 0.5f, cy, cz + length * 0.5f, MatTag.STEEL, false)
        } else {
            b.addBox(length, h, t, cx, cy, cz - w * 0.5f, mat)
            b.addBox(length, h, t, cx, cy, cz + w * 0.5f, mat)
            b.addBox(length, 0.22f, w + 0.15f, cx, cy + h - 0.22f, cz, mat)
            b.addBox(length, 0.08f, w - 0.2f, cx, cy, cz, MatTag.TREADPLATE, false)
            b.addBox(0.24f, h, 0.24f, cx - length * 0.5f, cy, cz - w * 0.5f, MatTag.STEEL, false)
            b.addBox(0.24f, h, 0.24f, cx + length * 0.5f, cy, cz - w * 0.5f, MatTag.STEEL, false)
            b.addBox(0.24f, h, 0.24f, cx - length * 0.5f, cy, cz + w * 0.5f, MatTag.STEEL, false)
            b.addBox(0.24f, h, 0.24f, cx + length * 0.5f, cy, cz + w * 0.5f, MatTag.STEEL, false)
        }
    }

    addWalkThroughContainer(-14.5f, 0f, 4.5f, 8.6f, 'x', MatTag.CONTAINER_RED)
    addWalkThroughContainer(14.5f, 0f, -4.5f, 8.6f, 'x', MatTag.CONTAINER_BLUE)
    addWalkThroughContainer(0f, 0f, -14.5f, 8.2f, 'z', MatTag.CONTAINER_GREEN)
    addWalkThroughContainer(0f, 0f, 14.5f, 8.2f, 'z', MatTag.CONTAINER_YELLOW)

    b.addCargoContainer(-24f, 0f, 10f, 'z', MapPropKind.CONTAINER_RED)
    b.addCargoContainer(-24f, 3.05f, 10f, 'z', MapPropKind.CONTAINER_GREEN)
    b.addCargoContainer(24f, 0f, -10f, 'z', MapPropKind.CONTAINER_BLUE)
    b.addCargoContainer(24f, 3.05f, -10f, 'z', MapPropKind.CONTAINER_RED)
    b.addCargoContainer(-18f, 0f, -16f, 'x', MapPropKind.CONTAINER_BLUE)
    b.addCargoContainer(18f, 0f, 16f, 'x', MapPropKind.CONTAINER_GREEN)

    b.addBox(11.0f, 0.26f, 8.4f, 0f, 2.8f, 0f, MatTag.TREADPLATE)
    b.addRamp(5.0f, 3.06f, 2.8f, -8.0f, 0f, 0f, 'x', 1, MatTag.TREADPLATE, MatTag.HAZARD)
    b.addRamp(5.0f, 3.06f, 2.8f, 8.0f, 0f, 0f, 'x', -1, MatTag.TREADPLATE, MatTag.HAZARD)
    b.addRailing('x', -4.1f, -5.3f, 5.3f, 3.06f, 0.96f, MatTag.HAZARD)
    b.addRailing('x', 4.1f, -5.3f, 5.3f, 3.06f, 0.96f, MatTag.HAZARD)
    b.addDetailedCrate(-1.8f, 3.06f, -1.6f, 1.5f, 1.1f, 1.5f)
    b.addDetailedCrate(1.8f, 3.06f, 1.6f, 1.5f, 1.1f, 1.5f)

    b.addBox(12.2f, 0.08f, 10.2f, -28f, 0f, -9f, MatTag.TILE, false)
    b.addWallWithOpenings('z', -22f, -14f, -4f, 0f, 3.3f, 0.4f, listOf(OpeningSpec(-10.6f, -7.4f, 0f, 2.55f)), MatTag.CONCRETE_WALL, MatTag.STEEL)
    b.addWallWithOpenings('z', -34f, -14f, -4f, 0f, 3.3f, 0.4f, listOf(OpeningSpec(-10.5f, -7.5f, 0f, 2.55f)), MatTag.CONCRETE_WALL, MatTag.STEEL)
    b.addWallWithOpenings('x', -4f, -34f, -22f, 0f, 3.3f, 0.4f, listOf(OpeningSpec(-29.5f, -26.5f, 0f, 2.55f)), MatTag.CONCRETE_WALL, MatTag.STEEL)
    b.addWallWithOpenings('x', -14f, -34f, -22f, 0f, 3.3f, 0.4f, listOf(OpeningSpec(-29.5f, -26.5f, 0.95f, 2.35f)), MatTag.CONCRETE_WALL, MatTag.STEEL, true)
    b.addBox(12.4f, 0.24f, 10.4f, -28f, 3.3f, -9f, MatTag.TREADPLATE)
    b.addAcUnit(-31f, 3.54f, -11f)
    b.addDetailedCrate(-25.8f, 0f, -6.8f, 1.4f, 0.95f, 1.1f)
    b.addRamp(5.0f, 3.54f, 2.8f, -19.5f, 0f, -9f, 'x', -1, MatTag.TREADPLATE, MatTag.HAZARD)
    b.addRailing('x', -4.0f, -33.6f, -22.4f, 3.54f, 0.92f, MatTag.HAZARD)

    b.addBox(12.2f, 0.08f, 10.2f, 28f, 0f, 9f, MatTag.TILE, false)
    b.addWallWithOpenings('z', 22f, 4f, 14f, 0f, 3.3f, 0.4f, listOf(OpeningSpec(7.4f, 10.6f, 0f, 2.55f)), MatTag.CONCRETE_WALL, MatTag.STEEL)
    b.addWallWithOpenings('z', 34f, 4f, 14f, 0f, 3.3f, 0.4f, listOf(OpeningSpec(7.4f, 10.6f, 0f, 2.55f)), MatTag.CONCRETE_WALL, MatTag.STEEL)
    b.addWallWithOpenings('x', 4f, 22f, 34f, 0f, 3.3f, 0.4f, listOf(OpeningSpec(26.5f, 29.5f, 0f, 2.55f)), MatTag.CONCRETE_WALL, MatTag.STEEL)
    b.addWallWithOpenings('x', 14f, 22f, 34f, 0f, 3.3f, 0.4f, listOf(OpeningSpec(26.5f, 29.5f, 0.95f, 2.35f)), MatTag.CONCRETE_WALL, MatTag.STEEL, true)
    b.addBox(12.4f, 0.24f, 10.4f, 28f, 3.3f, 9f, MatTag.TREADPLATE)
    b.addAcUnit(31f, 3.54f, 11f)
    b.addDetailedCrate(25.8f, 0f, 6.8f, 1.4f, 0.95f, 1.1f)
    b.addRamp(5.0f, 3.54f, 2.8f, 19.5f, 0f, 9f, 'x', 1, MatTag.TREADPLATE, MatTag.HAZARD)
    b.addRailing('x', 4.0f, 22.4f, 33.6f, 3.54f, 0.92f, MatTag.HAZARD)

    b.addForklift(-11.5f, -6.5f, 0.5f)
    b.addForklift(11.5f, 6.5f, -2.6f)
    b.addMilitaryTruck(28f, -20f, 1.57f, MatTag.STEEL)
    b.addLightPole(-22f, 20f, pi)
    b.addLightPole(22f, -20f, 0f)
    b.addLightPole(-10f, -24.6f, 0f)
    b.addLightPole(10f, 24.6f, pi)
    b.addLightPole(-38.2f, -15f, pi * 0.5f)
    b.addLightPole(38.2f, 15f, -pi * 0.5f)
    b.addJerseyBarrier(-7f, 0f, 19f, 3.2f, 'x')
    b.addJerseyBarrier(7f, 0f, -19f, 3.2f, 'x')

    b.addDetailedCrate(-12f, 0f, 16f, 1.4f, 1.35f, 1.4f)
    b.addDetailedCrate(12f, 0f, -16f, 1.4f, 1.35f, 1.4f)
    // Industrial wood pallet stacks next to forklifts, containers, and warehouses
    b.addWoodPalletStack(-13.8f, 0f, -7.4f, count = 2, rotY = 0.35f)
    b.addWoodPalletStack(13.8f, 0f, 7.4f, count = 2, rotY = -0.35f)
    b.addWoodPalletStack(-21.2f, 0f, 14.8f, count = 3, rotY = 0.08f)
    b.addWoodPalletStack(21.2f, 0f, -14.8f, count = 3, rotY = -0.08f)
    b.addWoodPalletStack(-10.1f, 0f, 16.1f, count = 2, rotY = 0.18f)
    b.addWoodPalletStack(10.1f, 0f, -16.1f, count = 2, rotY = -0.18f)
    b.addWoodPalletStack(-28.4f, 0f, -12.3f, count = 1, rotY = 0.05f)
    b.addWoodPalletStack(28.4f, 0f, 12.3f, count = 1, rotY = -0.05f)
    b.addDetailedBarrel(-5.5f, 0f, -7.2f, MatTag.BARREL_RED)
    b.addDetailedBarrel(-6.4f, 0f, -6.4f, MatTag.BARREL_HAZARD)
    b.addDetailedBarrel(5.5f, 0f, 7.2f, MatTag.BARREL_BLUE)
    b.addDetailedBarrel(6.4f, 0f, 6.4f, MatTag.BARREL_RED)
    b.addDetailedBarrel(-17f, 0f, 0f, MatTag.BARREL_HAZARD)
    b.addDetailedBarrel(17f, 0f, 0f, MatTag.BARREL_BLUE)

    // Rain-slicked port dock puddles & damp asphalt zones (catch the low golden-hour sun)
    b.addPuddle(-29.5f, 11.5f, 4.2f, 2.9f, rotY = 0.35f, seed = 1.1f)
    b.addPuddle(-26.0f, -2.5f, 3.8f, 2.6f, rotY = -0.28f, seed = 2.4f)
    b.addPuddle(-14.5f, 4.8f, 4.4f, 3.1f, rotY = 0.52f, seed = 3.7f)
    b.addPuddle(-13.8f, -10.4f, 3.6f, 2.5f, rotY = -0.45f, seed = 4.9f)
    b.addPuddle(-1.2f, -14.8f, 5.1f, 3.3f, rotY = 0.14f, seed = 6.2f)
    b.addPuddle(1.5f, 14.6f, 4.8f, 3.2f, rotY = -0.22f, seed = 7.5f)
    b.addPuddle(14.2f, -4.6f, 4.3f, 3.0f, rotY = 0.44f, seed = 8.8f)
    b.addPuddle(13.6f, 10.2f, 3.5f, 2.4f, rotY = -0.38f, seed = 10.1f)
    b.addPuddle(27.5f, -7.8f, 4.0f, 2.8f, rotY = 0.31f, seed = 11.4f)
    b.addPuddle(-31.5f, -14.5f, 3.8f, 2.7f, rotY = 0.18f, seed = 12.7f, wetnessOnly = true)
    b.addPuddle(31.0f, 14.2f, 3.9f, 2.6f, rotY = -0.24f, seed = 14.0f, wetnessOnly = true)

    return MapBuildResult(
        mapId = MapId.CARGO,
        boxes = b.boxes,
        cylinders = b.cylinders,
        props = b.props,
        puddles = b.puddles,
        colliders = b.colliders,
        blueSpawns = listOf(Vec3(-36f, 0f, 16f), Vec3(-36f, 0f, 0f), Vec3(-35f, 0f, -19f), Vec3(-30f, 0f, 19f)),
        redSpawns = listOf(Vec3(36f, 0f, -14f), Vec3(36f, 0f, 0f), Vec3(35f, 0f, 19f), Vec3(34.5f, 0f, -10.5f)),
        ffaSpawns = listOf(
            Vec3(-35f, 0f, -19f),
            Vec3(35f, 0f, 19f),
            Vec3(-35f, 0f, 19f),
            Vec3(35f, 0f, -14f),
            Vec3(0f, 0f, -21f),
            Vec3(0f, 0f, 21f)
        ),
        waypoints = listOf(
            Vec3(0f, 3.06f, 0f),
            Vec3(-14.5f, 0f, 4.5f),
            Vec3(14.5f, 0f, -4.5f),
            Vec3(0f, 0f, -14.5f),
            Vec3(0f, 0f, 14.5f),
            Vec3(-28f, 0f, -9f),
            Vec3(-28f, 3.54f, -9f),
            Vec3(28f, 0f, 9f),
            Vec3(28f, 3.54f, 9f),
            Vec3(-14f, 0f, -10f),
            Vec3(14f, 0f, 10f),
            Vec3(-14f, 0f, 14f),
            Vec3(14f, 0f, -14f)
        ),
        coverPoints = listOf(
            Vec3(-14.5f, 0f, 4.5f),
            Vec3(14.5f, 0f, -4.5f),
            Vec3(-28f, 0f, -9f),
            Vec3(28f, 0f, 9f),
            Vec3(-12f, 0f, 14.3f),
            Vec3(12f, 0f, -14.3f),
            Vec3(-1.8f, 3.06f, -3.0f),
            Vec3(1.8f, 3.06f, 3.0f)
        ),
        worldBounds = wb
    )
}
