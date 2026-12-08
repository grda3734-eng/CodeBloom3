package com.example.strikezone.render

import android.content.Context
import com.example.strikezone.engine.MapBuildResult
import com.example.strikezone.engine.MapPropKind

internal class MapPropStore {
    private val models = HashMap<MapPropKind, GlbWeaponModel>(10)
    private var oilBarrelUsesFallback = false
    private var nextLoadIndex = 0

    private val propSpecs: List<Pair<List<MapPropKind>, GlbNormalizeSpec>> = listOf(
        listOf(MapPropKind.BUS) to GlbNormalizeSpec(
            assetName = "prop_bus.glb",
            scale = 1f,
            pivotX = 0.065f,
            pivotY = 0.008f,
            pivotZ = 0.03f,
            preRotYDeg = -90f,
            useNodeHierarchy = true,
            maxTexDim = 512
        ),
        listOf(MapPropKind.SPORT_CAR_RED, MapPropKind.SPORT_CAR_BLUE) to GlbNormalizeSpec(
            assetName = "prop_sport_car.glb",
            scale = 0.245f,
            pivotX = -0.174f,
            pivotY = -2.008f,
            pivotZ = 0.004f,
            preRotYDeg = 90f,
            useNodeHierarchy = true,
            maxTexDim = 512
        ),
        listOf(MapPropKind.CONTAINER_RED) to GlbNormalizeSpec(
            assetName = "prop_container_red.glb",
            scale = 1f,
            pivotX = 0.031f,
            pivotY = 0.038f,
            pivotZ = 0.027f,
            preRotYDeg = 0f,
            useNodeHierarchy = true,
            maxTexDim = 512
        ),
        listOf(MapPropKind.CONTAINER_BLUE) to GlbNormalizeSpec(
            assetName = "prop_container_blue.glb",
            scale = 1f,
            pivotX = 0.031f,
            pivotY = 0.038f,
            pivotZ = 0.027f,
            preRotYDeg = 0f,
            useNodeHierarchy = true,
            maxTexDim = 512
        ),
        listOf(MapPropKind.CONTAINER_GREEN) to GlbNormalizeSpec(
            assetName = "prop_container_green.glb",
            scale = 1f,
            pivotX = 0.031f,
            pivotY = 0.038f,
            pivotZ = 0.027f,
            preRotYDeg = 0f,
            useNodeHierarchy = true,
            maxTexDim = 512
        ),
        listOf(MapPropKind.OIL_BARREL) to GlbNormalizeSpec(
            assetName = "prop_oil_barrel.glb",
            scale = 1.34f,
            pivotX = 0f,
            pivotY = 0f,
            pivotZ = 0f,
            preRotYDeg = 0f,
            useNodeHierarchy = true,
            maxTexDim = 512
        ),
        listOf(MapPropKind.WOOD_BARREL) to GlbNormalizeSpec(
            assetName = "prop_wood_barrel.glb",
            scale = 0.69f,
            pivotX = 0f,
            pivotY = -0.004f,
            pivotZ = 0f,
            preRotYDeg = 0f,
            useNodeHierarchy = true,
            maxTexDim = 512
        ),
        listOf(MapPropKind.WOOD_CRATE) to GlbNormalizeSpec(
            assetName = "prop_wood_crate.glb",
            scale = 4.1667f,
            pivotX = 0f,
            pivotY = 0f,
            pivotZ = 0f,
            preRotYDeg = 0f,
            useNodeHierarchy = true,
            maxTexDim = 512
        ),
        listOf(MapPropKind.CONCRETE_BARRIER) to GlbNormalizeSpec(
            assetName = "prop_concrete_barrier.glb",
            scale = 1f,
            pivotX = 0f,
            pivotY = -0.001f,
            pivotZ = 0f,
            preRotYDeg = 0f,
            useNodeHierarchy = true,
            maxTexDim = 512
        ),
        listOf(MapPropKind.STREET_LAMP) to GlbNormalizeSpec(
            assetName = "prop_street_lamp.glb",
            scale = 0.42f,
            pivotX = -1.417f,
            pivotY = -7.6725f,
            pivotZ = 0.478f,
            preRotYDeg = -90f,
            useNodeHierarchy = true,
            maxTexDim = 512
        ),
        listOf(MapPropKind.WOOD_PALLET) to GlbNormalizeSpec(
            assetName = "prop_wood_pallet.glb",
            scale = 1.0f,
            pivotX = 0.6505f,
            pivotY = -0.169f,
            pivotZ = 0.652f,
            preRotYDeg = 0f,
            useNodeHierarchy = true,
            maxTexDim = 512
        ),
        listOf(MapPropKind.ATTACK_CHOPPER) to GlbNormalizeSpec(
            assetName = "prop_attack_chopper.glb",
            scale = 0.78f,
            pivotX = 5.40f,
            pivotY = -1.82f,
            pivotZ = 2.20f,
            preRotYDeg = 90f,
            useNodeHierarchy = true,
            maxTexDim = 512
        ),
        listOf(MapPropKind.SHERMAN_TANK) to GlbNormalizeSpec(
            assetName = "prop_sherman_tank.glb",
            scale = 0.62f,
            pivotX = 0f,
            pivotY = 0f,
            pivotZ = 0f,
            preRotYDeg = 180f,
            useNodeHierarchy = true,
            maxTexDim = 768
        )
    )

    fun loadAll(context: Context, tex: TextureStore) {
        while (loadNext(context, tex)) {
            // load all remaining props
        }
    }

    /** Loads a single remaining prop model. Returns true while more props remain. */
    fun loadNext(context: Context, tex: TextureStore): Boolean {
        while (nextLoadIndex < propSpecs.size) {
            val (kinds, spec) = propSpecs[nextLoadIndex++]
            if (!GlbWeaponModel.assetExists(context, spec.assetName)) {
                continue
            }
            val model = GlbWeaponModel()
            if (model.loadFromAssets(context, spec, tex.whiteTexId, tex.defaultPbrTexId)) {
                for (kind in kinds) {
                    models[kind] = model
                }
            }
            if (MapPropKind.WOOD_BARREL in kinds && MapPropKind.OIL_BARREL !in models) {
                models[MapPropKind.WOOD_BARREL]?.let { wood ->
                    models[MapPropKind.OIL_BARREL] = wood
                    oilBarrelUsesFallback = true
                }
            }
            return nextLoadIndex < propSpecs.size
        }
        if (MapPropKind.OIL_BARREL !in models) {
            models[MapPropKind.WOOD_BARREL]?.let { wood ->
                models[MapPropKind.OIL_BARREL] = wood
                oilBarrelUsesFallback = true
            }
        }
        return false
    }

    fun drawMapProps(
        map: MapBuildResult,
        pbr: PbrProgram,
        shadowProg: ShadowProgram?,
        dc: DrawContext,
        shadowPass: Boolean
    ) {
        val props = map.props
        if (props.isEmpty()) return

        for (i in props.indices) {
            val spec = props[i]
            val model = models[spec.kind]?.takeIf { it.isLoaded } ?: continue

            Mat4.makeTranslation(dc.groupRoot, spec.x, spec.y, spec.z)
            if (spec.rotY != 0f) {
                Mat4.rotateY(dc.groupRoot, spec.rotY, dc.tmpMat, dc.scratch)
            }
            if (spec.scaleX != 1f || spec.scaleY != 1f || spec.scaleZ != 1f) {
                Mat4.scale(dc.groupRoot, spec.scaleX, spec.scaleY, spec.scaleZ)
            }

            val paintOverride = when (spec.kind) {
                MapPropKind.SPORT_CAR_RED -> Triple(0.80f, 0.10f, 0.13f)
                MapPropKind.SPORT_CAR_BLUE -> Triple(0.11f, 0.56f, 0.74f)
                else -> null
            }
            val isFallbackOil = spec.kind == MapPropKind.OIL_BARREL && oilBarrelUsesFallback
            val tintR = if (isFallbackOil) spec.tintR * 0.34f else spec.tintR
            val tintG = if (isFallbackOil) spec.tintG * 0.38f else spec.tintG
            val tintB = if (isFallbackOil) spec.tintB * 0.44f else spec.tintB

            model.drawProp(
                rootMat = dc.groupRoot,
                pbr = pbr,
                dc = dc,
                tintR = tintR,
                tintG = tintG,
                tintB = tintB,
                primaryPaintOverride = paintOverride,
                shadowPass = shadowPass,
                shadowProg = shadowProg
            )
        }
    }

    fun dispose() {
        models.values.distinct().forEach { it.dispose() }
        models.clear()
        oilBarrelUsesFallback = false
        nextLoadIndex = 0
    }
}
