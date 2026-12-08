package com.example.strikezone.engine

import com.example.strikezone.model.ColliderBox
import com.example.strikezone.model.MapId
import com.example.strikezone.model.WorldBounds

enum class MatTag {
    ASPHALT,
    GRASS,
    CURB,
    BLUE_STUCCO,
    YELLOW_STUCCO,
    PLASTER,
    OAK_FLOOR,
    BRICK,
    ROOF,
    TRIM_WHITE,
    WINDOW,
    BARREL_RED,
    BARREL_BLUE,
    BARREL_HAZARD,
    DOCK_CONCRETE,
    CONTAINER_RED,
    CONTAINER_BLUE,
    CONTAINER_YELLOW,
    CONTAINER_GREEN,
    STEEL,
    TREADPLATE,
    CONCRETE_WALL,
    WOOD,
    TILE,
    WATER,
    SANDSTONE,
    TERRACOTTA,
    AWNING_BLUE,
    AWNING_RED,
    HAZARD,
    TARGET_RED,
    STRIPE_GOLD,
    NUKETOWN_SIGN,
    BUS_YELLOW,
    CAR_TEAL,
    CAR_RED,
    MILITARY_GREEN,
    TIRE_BLACK,
    GLASS_DARK,
    CHROME,
    CAR_GRILLE,
    HEADLIGHT,
    TAILLIGHT,
    WHEEL_RIM,
    WOOD_CRATE,
    SANDBAG,
    STONE_PAVING,
    DOOR_WOOD,
    METAL_SHUTTER,
    AC_UNIT,
    CANVAS_OLIVE
}

enum class MapShape {
    BOX,
    WEDGE
}

data class MapBoxSpec(
    val cx: Float,
    val cy: Float,
    val cz: Float,
    val w: Float,
    val h: Float,
    val d: Float,
    val mat: MatTag,
    val rotX: Float = 0f,
    val rotY: Float = 0f,
    val rotZ: Float = 0f,
    val shape: MapShape = MapShape.BOX
)

data class MapCylSpec(
    val cx: Float,
    val cy: Float,
    val cz: Float,
    val radius: Float,
    val height: Float,
    val mat: MatTag,
    val rotX: Float = 0f,
    val rotY: Float = 0f,
    val rotZ: Float = 0f
)

enum class MapPropKind {
    BUS,
    SPORT_CAR_RED,
    SPORT_CAR_BLUE,
    CONTAINER_RED,
    CONTAINER_BLUE,
    CONTAINER_GREEN,
    OIL_BARREL,
    WOOD_BARREL,
    WOOD_CRATE,
    CONCRETE_BARRIER,
    ATTACK_CHOPPER,
    STREET_LAMP,
    WOOD_PALLET,
    SHERMAN_TANK
}

data class MapPropSpec(
    val kind: MapPropKind,
    val x: Float,
    val y: Float,
    val z: Float,
    val rotY: Float = 0f,
    val scaleX: Float = 1f,
    val scaleY: Float = 1f,
    val scaleZ: Float = 1f,
    val tintR: Float = 1f,
    val tintG: Float = 1f,
    val tintB: Float = 1f
)

data class MapPuddleSpec(
    val x: Float,
    val y: Float,
    val z: Float,
    val rx: Float,
    val rz: Float,
    val rotY: Float = 0f,
    val seed: Float = 0f,
    val wetnessOnly: Boolean = false
)

data class MapBuildResult(
    val mapId: MapId,
    val boxes: List<MapBoxSpec>,
    val cylinders: List<MapCylSpec>,
    val props: List<MapPropSpec> = emptyList(),
    val puddles: List<MapPuddleSpec> = emptyList(),
    val colliders: List<ColliderBox>,
    val blueSpawns: List<Vec3>,
    val redSpawns: List<Vec3>,
    val ffaSpawns: List<Vec3>,
    val waypoints: List<Vec3>,
    val coverPoints: List<Vec3>,
    val worldBounds: WorldBounds
) {
    /**
     * Returns 0 if dry, 1 if on damp outer rim / wet-only patch, 2 if standing in water puddle.
     */
    fun getWaterLevelAt(px: Float, py: Float, pz: Float): Int {
        var best = 0
        for (i in puddles.indices) {
            val p = puddles[i]
            val dy = py - p.y
            if (dy < -0.28f || dy > 0.35f) continue
            val dx = px - p.x
            val dz = pz - p.z
            val c = kotlin.math.cos(-p.rotY)
            val s = kotlin.math.sin(-p.rotY)
            val lx = (dx * c - dz * s) / p.rx
            val lz = (dx * s + dz * c) / p.rz
            val r2 = lx * lx + lz * lz
            if (r2 > 0.78f) continue
            if (!p.wetnessOnly && r2 < 0.46f) return 2
            if (r2 < 0.72f) best = 1
        }
        return best
    }
}
