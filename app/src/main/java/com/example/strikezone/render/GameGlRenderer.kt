package com.example.strikezone.render

import android.content.Context
import android.opengl.GLES30
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.example.strikezone.engine.GameEngine
import com.example.strikezone.model.GameConstants
import com.example.strikezone.model.GamePhase
import com.example.strikezone.model.GraphicsQuality
import com.example.strikezone.model.MapId
import com.example.strikezone.model.MeleeId
import com.example.strikezone.model.WeaponId
import java.nio.IntBuffer
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.max
import kotlin.math.sqrt

class GameGlRenderer(private val appContext: Context) : GLSurfaceView.Renderer {
    private val dc = DrawContext()
    private val prims = PrimitiveLibrary()
    private val tex = TextureStore()
    private val glbWeapons: Map<WeaponId, GlbWeaponModel> = mapOf(
        WeaponId.M4A1 to GlbWeaponModel(),
        WeaponId.AK47 to GlbWeaponModel(),
        WeaponId.AKS_TACTICAL to GlbWeaponModel()
    )
    private val glbMelees: Map<MeleeId, GlbWeaponModel> = mapOf(
        MeleeId.WRENCH to GlbWeaponModel(),
        MeleeId.KATANA to GlbWeaponModel(),
        MeleeId.KNIFE to GlbWeaponModel()
    )
    private val mapProps = MapPropStore()

    private lateinit var skyProg: SkyProgram
    private lateinit var shadowProg: ShadowProgram
    private lateinit var pbrProg: PbrProgram
    private lateinit var puddleProg: WaterPuddleProgram
    private lateinit var unlitProg: UnlitProgram

    private var mapBatches: List<MapBatch> = emptyList()
    private var builtMapRevision = -1

    private var shadowFboId = 0
    private var shadowDepthTexId = 0
    private var shadowSize = 1024
    private var shadowAvailable = false

    private var viewW = 1280
    private var viewH = 720
    private var lastFrameNs = 0L
    private var simStartNs = 0L
    private var initStage = 0

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES30.glEnable(GLES30.GL_DEPTH_TEST)
        GLES30.glDepthFunc(GLES30.GL_LEQUAL)
        GLES30.glEnable(GLES30.GL_CULL_FACE)
        GLES30.glCullFace(GLES30.GL_BACK)
        GLES30.glClearColor(0.05f, 0.08f, 0.13f, 1f)

        // Reset staged initialization so the first frame commits immediately
        // without blocking Android's SurfaceSyncGroup 1000ms window handshake.
        disposeMapBatches()
        GlbFpsHandsModel.dispose()
        builtMapRevision = -1
        shadowFboId = 0
        shadowDepthTexId = 0
        shadowAvailable = false
        initStage = 0
        lastFrameNs = System.nanoTime()
        simStartNs = lastFrameNs
    }

    private fun stepIncrementalInit(): Boolean {
        when (initStage) {
            0 -> {
                // First frame: present cleared surface immediately for SurfaceSyncGroup
                initStage = 1
                return false
            }
            1 -> {
                prims.init()
                skyProg = SkyProgram()
                shadowProg = ShadowProgram()
                pbrProg = PbrProgram()
                puddleProg = WaterPuddleProgram()
                unlitProg = UnlitProgram()
                initShadowFbo(1024)
                initStage = 2
                return false
            }
            2 -> {
                tex.init(appContext)
                initStage = 3
                lastFrameNs = System.nanoTime()
                return false
            }
            3 -> {
                glbWeapons[WeaponId.M4A1]?.loadFromAssets(
                    appContext,
                    GlbNormalizeSpec(
                        assetName = "mk18.glb",
                        scale = 1.18f,
                        pivotX = 0f,
                        pivotY = 0.116f,
                        pivotZ = 0.065f,
                        preRotYDeg = 180f,
                        useNodeHierarchy = true,
                        maxTexDim = 1024
                    )
                )
                glbWeapons[WeaponId.AK47]?.loadFromAssets(appContext, "ak_47.glb")
                glbWeapons[WeaponId.AKS_TACTICAL]?.loadFromAssets(
                    appContext,
                    GlbNormalizeSpec(
                        assetName = "akriflefbx.glb",
                        scale = 0.90f,
                        pivotX = 0.0059f,
                        pivotY = 0.030f,
                        pivotZ = 0f,
                        preRotYDeg = 180f,
                        useNodeHierarchy = true
                    )
                )
                initStage = 4
            }
            4 -> {
                glbMelees[MeleeId.WRENCH]?.loadFromAssets(
                    appContext,
                    GlbNormalizeSpec(
                        assetName = "adjustable_wrench.glb",
                        scale = 0.00043f,
                        pivotX = 0f,
                        pivotY = 0f,
                        pivotZ = -210f,
                        preRotYDeg = 180f,
                        useNodeHierarchy = true
                    )
                )
                glbMelees[MeleeId.KATANA]?.loadFromAssets(
                    appContext,
                    GlbNormalizeSpec(
                        assetName = "katana.glb",
                        scale = 0.52f,
                        pivotX = 0f,
                        pivotY = -0.58f,
                        pivotZ = 0f,
                        preRotXDeg = -90f,
                        preRotYDeg = 0f,
                        preRotZDeg = 90f,
                        useNodeHierarchy = true
                    )
                )
                glbMelees[MeleeId.KNIFE]?.loadFromAssets(
                    appContext,
                    GlbNormalizeSpec(
                        assetName = "model_combat_knife.glb",
                        scale = 1.05f,
                        pivotX = 0.085f,
                        pivotY = -0.0585f,
                        pivotZ = 0f,
                        preRotYDeg = -90f,
                        useNodeHierarchy = true
                    )
                )
                initStage = 5
            }
            5 -> {
                GlbFpsHandsModel.loadFromAssets(appContext)
                initStage = 6
            }
            6 -> {
                if (!mapProps.loadNext(appContext, tex)) {
                    initStage = 7
                }
            }
            else -> Unit
        }
        return true
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        viewW = max(1, width)
        viewH = max(1, height)
        GLES30.glViewport(0, 0, viewW, viewH)
    }

    override fun onDrawFrame(gl: GL10?) {
        if (!stepIncrementalInit()) {
            GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT or GLES30.GL_DEPTH_BUFFER_BIT)
            return
        }
        val settings = GameEngine.settingsFlow.value
        val targetFps = max(24, settings.targetFps)
        val minStepNs = 1_000_000_000L / targetFps
        val nowBeforeSleep = System.nanoTime()
        val elapsedNs = nowBeforeSleep - lastFrameNs
        if (lastFrameNs != 0L && elapsedNs in 1 until minStepNs) {
            val sleepMs = (minStepNs - elapsedNs) / 1_000_000L
            if (sleepMs > 0L) {
                try {
                    Thread.sleep(sleepMs)
                } catch (_: InterruptedException) {
                }
            }
        }

        val nowNs = System.nanoTime()
        val rawDt = if (lastFrameNs == 0L) 0.016f else ((nowNs - lastFrameNs) / 1_000_000_000f)
        lastFrameNs = nowNs
        val timeSec = (nowNs - simStartNs) / 1_000_000_000f

        GameEngine.stepSimulation(rawDt)

        val qualityTier = when (settings.graphicsQuality) {
            GraphicsQuality.LOW -> 0
            GraphicsQuality.MEDIUM -> 1
            GraphicsQuality.HIGH -> 2
            GraphicsQuality.ULTRA -> 3
        }
        val desiredShadow = when (settings.graphicsQuality) {
            GraphicsQuality.LOW -> 512
            GraphicsQuality.MEDIUM -> 1024
            GraphicsQuality.HIGH -> 1536
            GraphicsQuality.ULTRA -> 2048
        }
        if (desiredShadow != shadowSize && qualityTier > 0) {
            initShadowFbo(desiredShadow)
        }

        val curMapRev = GameEngine.mapRevision
        val curMap = GameEngine.currentMap
        if (curMap != null && curMapRev != builtMapRevision) {
            disposeMapBatches()
            mapBatches = RendererDrawHelpers.buildMapBatches(curMap)
            builtMapRevision = curMapRev
        }

        // Snapshot scene state atomically under simLock
        val phase: GamePhase
        val mapCfg = GameConstants.MAPS.getValue(GameEngine.selectedMap)
        val camX: Float; val camY: Float; val camZ: Float
        val camPitch: Float; val camYaw: Float; val camRoll: Float; val camFov: Float
        val muzzleX: Float; val muzzleY: Float; val muzzleZ: Float
        val muzzleInt: Float; val muzzleMythic: Boolean
        val skin = GameEngine.selectedSkin
        val pBodyFlags: Int

        synchronized(GameEngine.simLock) {
            phase = GameEngine.gamePhase
            camX = GameEngine.cameraPos.x
            camY = GameEngine.cameraPos.y
            camZ = GameEngine.cameraPos.z
            camPitch = GameEngine.cameraPitch
            camYaw = GameEngine.cameraYaw
            camRoll = GameEngine.cameraRoll
            camFov = GameEngine.cameraFov
            muzzleX = GameEngine.muzzleLightPos.x
            muzzleY = GameEngine.muzzleLightPos.y
            muzzleZ = GameEngine.muzzleLightPos.z
            muzzleInt = GameEngine.muzzleLightIntensity
            muzzleMythic = GameEngine.muzzleLightMythic
            pBodyFlags = GameEngine.snapshotPlayerBody(playerBodySnap)
        }
        val playerAlive = (pBodyFlags and 1) != 0
        val playerSliding = (pBodyFlags and 2) != 0
        val playerGrounded = (pBodyFlags and 4) != 0
        val playerVmVisible = (pBodyFlags and 8) != 0

        val aspect = viewW.toFloat() / viewH.toFloat()
        Matrix.perspectiveM(dc.projMat, 0, camFov, aspect, 0.08f, 260f)
        Matrix.invertM(dc.invProjMat, 0, dc.projMat, 0)

        Mat4.setCameraWorldYXZ(dc.camWorld, camX, camY, camZ, camPitch, camYaw, camRoll)
        Matrix.invertM(dc.viewMat, 0, dc.camWorld, 0)
        Matrix.multiplyMM(dc.vpMat, 0, dc.projMat, 0, dc.viewMat, 0)

        dc.camRight[0] = dc.camWorld[0]; dc.camRight[1] = dc.camWorld[1]; dc.camRight[2] = dc.camWorld[2]
        dc.camUp[0] = dc.camWorld[4]; dc.camUp[1] = dc.camWorld[5]; dc.camUp[2] = dc.camWorld[6]
        dc.camFwd[0] = -dc.camWorld[8]; dc.camFwd[1] = -dc.camWorld[9]; dc.camFwd[2] = -dc.camWorld[10]

        val sx = mapCfg.sunPosition.first
        val sy = mapCfg.sunPosition.second
        val sz = mapCfg.sunPosition.third
        val sLen = max(0.001f, sqrt(sx * sx + sy * sy + sz * sz))
        val sunDirX = sx / sLen; val sunDirY = sy / sLen; val sunDirZ = sz / sLen

        val useShadows = shadowAvailable && qualityTier > 0
        if (useShadows) {
            // Focus shadow frustum around camera (tighter on HIGH/ULTRA for razor-clean crisp penumbra)
            // and snap center to shadow texel grid so shadows NEVER shimmer while moving!
            val shadowRadius = when (qualityTier) {
                1 -> 44f
                2 -> 38f
                else -> 34f
            }
            val centerX = if (phase == GamePhase.LOBBY) 0f else camX.coerceIn(-28f, 28f)
            val centerZ = if (phase == GamePhase.LOBBY) 0f else camZ.coerceIn(-24f, 24f)
            val worldUnitsPerTexel = (shadowRadius * 2f) / shadowSize.toFloat()
            val snapX = kotlin.math.floor(centerX / worldUnitsPerTexel) * worldUnitsPerTexel
            val snapZ = kotlin.math.floor(centerZ / worldUnitsPerTexel) * worldUnitsPerTexel

            Matrix.setLookAtM(
                dc.lightViewMat, 0,
                snapX + sunDirX * 56f, sunDirY * 56f, snapZ + sunDirZ * 56f,
                snapX, 0f, snapZ,
                0f, 1f, 0f
            )
            Matrix.orthoM(dc.lightProjMat, 0, -shadowRadius, shadowRadius, -shadowRadius, shadowRadius, 4f, 130f)
            Matrix.multiplyMM(dc.lightSpaceMat, 0, dc.lightProjMat, 0, dc.lightViewMat, 0)

            GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, shadowFboId)
            GLES30.glViewport(0, 0, shadowSize, shadowSize)
            GLES30.glClear(GLES30.GL_DEPTH_BUFFER_BIT)
            GLES30.glCullFace(GLES30.GL_FRONT)
            shadowProg.setLightSpace(dc.lightSpaceMat)
            Mat4.identity(dc.model)
            shadowProg.setModel(dc.model)
            for (b in mapBatches) {
                if (!b.transparent) b.geometry.draw()
            }
            if (curMap != null) {
                mapProps.drawMapProps(curMap, pbrProg, shadowProg, dc, shadowPass = true)
            }
            if (phase != GamePhase.LOBBY) {
                synchronized(GameEngine.simLock) {
                    WorldEntitiesRenderer.drawBotsAndCratesPbr(
                        GameEngine.botManager, GameEngine.supplyDrops, skin,
                        prims, tex, glbWeapons, glbMelees, pbrProg, shadowProg, dc, shadowPass = true, timeSec = timeSec
                    )
                }
                if (playerAlive) {
                    drawLocalPlayerBody(
                        camYaw = camYaw,
                        sliding = playerSliding,
                        grounded = playerGrounded,
                        timeSec = timeSec,
                        shadowPass = true
                    )
                }
            }
            GLES30.glCullFace(GLES30.GL_BACK)
            GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, 0)
            GLES30.glViewport(0, 0, viewW, viewH)
        } else {
            Mat4.identity(dc.lightSpaceMat)
        }

        // Main Screen Pass
        GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT or GLES30.GL_DEPTH_BUFFER_BIT)

        // 1. Sky Dome
        GLES30.glDisable(GLES30.GL_DEPTH_TEST)
        GLES30.glDepthMask(false)
        GLES30.glDisable(GLES30.GL_CULL_FACE)
        val cloudCoverage = when (GameEngine.selectedMap) {
            MapId.NUKETOWN -> 0.48f
            MapId.CARGO -> 0.68f
            MapId.KILLHOUSE -> 0.54f
            MapId.BAZAAR -> 0.30f
        }
        skyProg.setUniforms(
            dc.invProjMat, dc.camWorld,
            sunDirX, sunDirY, sunDirZ,
            redF(mapCfg.skyTop), greenF(mapCfg.skyTop), blueF(mapCfg.skyTop),
            redF(mapCfg.skyBottom), greenF(mapCfg.skyBottom), blueF(mapCfg.skyBottom),
            redF(mapCfg.fogColor), greenF(mapCfg.fogColor), blueF(mapCfg.fogColor),
            sunR = redF(mapCfg.sunColor),
            sunG = greenF(mapCfg.sunColor),
            sunB = blueF(mapCfg.sunColor),
            timeSec = timeSec,
            cloudCoverage = cloudCoverage,
            qualityTier = qualityTier
        )
        prims.get(PrimitiveShape.QUAD).draw()
        GLES30.glEnable(GLES30.GL_CULL_FACE)
        GLES30.glDepthMask(true)
        GLES30.glEnable(GLES30.GL_DEPTH_TEST)

        // 2. World Opaque Geometry
        val mColR = if (muzzleMythic) 0.52f * muzzleInt else 1.0f * muzzleInt
        val mColG = if (muzzleMythic) 0.36f * muzzleInt else 0.72f * muzzleInt
        val mColB = if (muzzleMythic) 1.0f * muzzleInt else 0.34f * muzzleInt

        pbrProg.beginFrame(
            vp = dc.vpMat,
            lightSpace = dc.lightSpaceMat,
            camX = camX, camY = camY, camZ = camZ,
            sunDirX = sunDirX, sunDirY = sunDirY, sunDirZ = sunDirZ,
            sunR = redF(mapCfg.sunColor) * mapCfg.sunIntensity,
            sunG = greenF(mapCfg.sunColor) * mapCfg.sunIntensity,
            sunB = blueF(mapCfg.sunColor) * mapCfg.sunIntensity,
            skyR = redF(mapCfg.ambientSky) * 0.78f,
            skyG = greenF(mapCfg.ambientSky) * 0.78f,
            skyB = blueF(mapCfg.ambientSky) * 0.78f,
            gndR = redF(mapCfg.ambientGround) * 0.66f,
            gndG = greenF(mapCfg.ambientGround) * 0.66f,
            gndB = blueF(mapCfg.ambientGround) * 0.66f,
            fogR = redF(mapCfg.fogColor),
            fogG = greenF(mapCfg.fogColor),
            fogB = blueF(mapCfg.fogColor),
            fogDensity = mapCfg.fogDensity,
            shadowsEnabled = useShadows,
            shadowTexId = if (useShadows) shadowDepthTexId else tex.whiteTexId,
            timeSec = timeSec,
            muzzleX = muzzleX, muzzleY = muzzleY, muzzleZ = muzzleZ,
            muzzleR = mColR, muzzleG = mColG, muzzleB = mColB,
            shadowMapSize = shadowSize,
            qualityTier = qualityTier,
            horizonR = redF(mapCfg.skyBottom),
            horizonG = greenF(mapCfg.skyBottom),
            horizonB = blueF(mapCfg.skyBottom)
        )

        Mat4.identity(dc.model)
        Mat4.computeNormalMatrix3x3(dc.normalMat3, dc.model)
        for (b in mapBatches) {
            if (b.transparent) continue
            val surf = tex.getMapSurface(b.matTag)
            val props = RendererDrawHelpers.mapProps(b.matTag)
            pbrProg.setObject(
                dc.model, dc.normalMat3, surf.albedoTexId, surf.pbrTexId,
                emissiveR = props.emissiveR, emissiveG = props.emissiveG, emissiveB = props.emissiveB,
                opacity = props.opacity, metalness = props.metalness, roughness = props.roughness,
                bumpScale = props.bumpScale
            )
            b.geometry.draw()
        }

        if (curMap != null) {
            mapProps.drawMapProps(curMap, pbrProg, null, dc, shadowPass = false)
        }

        if (phase != GamePhase.LOBBY) {
            synchronized(GameEngine.simLock) {
                WorldEntitiesRenderer.drawBotsAndCratesPbr(
                    GameEngine.botManager, GameEngine.supplyDrops, skin,
                    prims, tex, glbWeapons, glbMelees, pbrProg, null, dc, shadowPass = false, timeSec = timeSec
                )
            }
            // True First-Person full body awareness (torso, plate carrier, belt, holster, animated legs & boots)
            if (playerAlive && playerVmVisible) {
                drawLocalPlayerBody(
                    camYaw = camYaw,
                    sliding = playerSliding,
                    grounded = playerGrounded,
                    timeSec = timeSec,
                    shadowPass = false
                )
            }
        }

        // 2.5 Reflective Ground Water Puddles & Damp Patches
        if (curMap != null && curMap.puddles.isNotEmpty()) {
            val ripplesSnap = synchronized(GameEngine.simLock) { GameEngine.vfx.waterRipples.copyOf() }
            puddleProg.drawPuddles(
                puddles = curMap.puddles,
                quad = prims.get(PrimitiveShape.QUAD),
                dc = dc,
                vp = dc.vpMat,
                lightSpace = dc.lightSpaceMat,
                camX = camX, camY = camY, camZ = camZ,
                sunDirX = sunDirX, sunDirY = sunDirY, sunDirZ = sunDirZ,
                sunR = redF(mapCfg.sunColor),
                sunG = greenF(mapCfg.sunColor),
                sunB = blueF(mapCfg.sunColor),
                skyTopR = redF(mapCfg.skyTop),
                skyTopG = greenF(mapCfg.skyTop),
                skyTopB = blueF(mapCfg.skyTop),
                skyBotR = redF(mapCfg.skyBottom),
                skyBotG = greenF(mapCfg.skyBottom),
                skyBotB = blueF(mapCfg.skyBottom),
                fogR = redF(mapCfg.fogColor),
                fogG = greenF(mapCfg.fogColor),
                fogB = blueF(mapCfg.fogColor),
                fogDensity = mapCfg.fogDensity,
                timeSec = timeSec,
                qualityTier = qualityTier,
                shadowsEnabled = useShadows,
                shadowMapSize = shadowSize,
                shadowTexId = if (useShadows) shadowDepthTexId else tex.whiteTexId,
                ripplesPacked32 = ripplesSnap
            )
            // Restore PbrProgram active state for translucent map batches (windows & harbor water)
            pbrProg.beginFrame(
                vp = dc.vpMat,
                lightSpace = dc.lightSpaceMat,
                camX = camX, camY = camY, camZ = camZ,
                sunDirX = sunDirX, sunDirY = sunDirY, sunDirZ = sunDirZ,
                sunR = redF(mapCfg.sunColor) * mapCfg.sunIntensity,
                sunG = greenF(mapCfg.sunColor) * mapCfg.sunIntensity,
                sunB = blueF(mapCfg.sunColor) * mapCfg.sunIntensity,
                skyR = redF(mapCfg.ambientSky) * 0.78f,
                skyG = greenF(mapCfg.ambientSky) * 0.78f,
                skyB = blueF(mapCfg.ambientSky) * 0.78f,
                gndR = redF(mapCfg.ambientGround) * 0.66f,
                gndG = greenF(mapCfg.ambientGround) * 0.66f,
                gndB = blueF(mapCfg.ambientGround) * 0.66f,
                fogR = redF(mapCfg.fogColor),
                fogG = greenF(mapCfg.fogColor),
                fogB = blueF(mapCfg.fogColor),
                fogDensity = mapCfg.fogDensity,
                shadowsEnabled = useShadows,
                shadowTexId = if (useShadows) shadowDepthTexId else tex.whiteTexId,
                timeSec = timeSec,
                muzzleX = muzzleX, muzzleY = muzzleY, muzzleZ = muzzleZ,
                muzzleR = mColR, muzzleG = mColG, muzzleB = mColB,
                shadowMapSize = shadowSize,
                qualityTier = qualityTier,
                horizonR = redF(mapCfg.skyBottom),
                horizonG = greenF(mapCfg.skyBottom),
                horizonB = blueF(mapCfg.skyBottom)
            )
        }

        // 3. World Translucent (Windows & Water) + VFX + Bot/Crate Floating Pills
        GLES30.glEnable(GLES30.GL_BLEND)
        GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE_MINUS_SRC_ALPHA)
        GLES30.glDepthMask(false)
        Mat4.identity(dc.model)
        Mat4.computeNormalMatrix3x3(dc.normalMat3, dc.model)
        for (b in mapBatches) {
            if (!b.transparent) continue
            val surf = tex.getMapSurface(b.matTag)
            val props = RendererDrawHelpers.mapProps(b.matTag)
            pbrProg.setObject(
                dc.model, dc.normalMat3, surf.albedoTexId, surf.pbrTexId,
                opacity = props.opacity, metalness = props.metalness, roughness = props.roughness,
                bumpScale = props.bumpScale, isWater = props.isWater
            )
            b.geometry.draw()
        }
        GLES30.glDepthMask(true)
        GLES30.glDisable(GLES30.GL_BLEND)

        if (phase != GamePhase.LOBBY) {
            synchronized(GameEngine.simLock) {
                unlitProg.begin(dc.vpMat)
                WorldEntitiesRenderer.drawTranslucentVfxAndBadges(
                    GameEngine.botManager, GameEngine.supplyDrops, GameEngine.vfx, GameEngine.selectedMode,
                    prims, tex, unlitProg, dc, qualityTier
                )
                if (playerAlive && playerGrounded) {
                    val fwdX = -kotlin.math.sin(camYaw)
                    val fwdZ = -kotlin.math.cos(camYaw)
                    val backOff = if (playerSliding) 0.04f else 0.18f
                    GLES30.glEnable(GLES30.GL_BLEND)
                    GLES30.glDepthMask(false)
                    GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE_MINUS_SRC_ALPHA)
                    Mat4.makeTranslation(
                        dc.model,
                        playerBodySnap[0] - fwdX * backOff,
                        playerBodySnap[1] + 0.025f,
                        playerBodySnap[2] - fwdZ * backOff
                    )
                    Mat4.rotateX(dc.model, -kotlin.math.PI.toFloat() * 0.5f, dc.tmpMat, dc.scratch)
                    Mat4.scale(dc.model, 0.92f, 0.92f, 1f)
                    unlitProg.setObject(dc.model, tex.shadowBlobTexId, 1f, 1f, 1f, 0.65f)
                    prims.get(PrimitiveShape.QUAD).draw()
                    GLES30.glDepthMask(true)
                    GLES30.glDisable(GLES30.GL_BLEND)
                }
            }
        }

        // 4. Overlay Pass (Lobby Showcase OR First-Person ViewModel)
        GLES30.glClear(GLES30.GL_DEPTH_BUFFER_BIT)
        if (phase == GamePhase.LOBBY) {
            synchronized(GameEngine.simLock) {
                ShowcaseAndViewModelRenderer.renderLobbyShowcase(aspect, prims, tex, glbWeapons, glbMelees, pbrProg, dc, timeSec)
            }
        } else if (phase == GamePhase.PLAYING || phase == GamePhase.PAUSED) {
            val vm = synchronized(GameEngine.simLock) { GameEngine.viewModelState }
            ShowcaseAndViewModelRenderer.renderFirstPersonViewModel(aspect, vm, prims, tex, glbWeapons, glbMelees, pbrProg, dc, timeSec)
        }
    }

    private fun initShadowFbo(size: Int) {
        if (shadowFboId != 0) {
            GLES30.glDeleteFramebuffers(1, intArrayOf(shadowFboId), 0)
            shadowFboId = 0
        }
        if (shadowDepthTexId != 0) {
            GLES30.glDeleteTextures(1, intArrayOf(shadowDepthTexId), 0)
            shadowDepthTexId = 0
        }

        shadowSize = size
        val texArr = IntArray(1)
        val fboArr = IntArray(1)
        GLES30.glGenTextures(1, texArr, 0)
        shadowDepthTexId = texArr[0]
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, shadowDepthTexId)
        GLES30.glTexImage2D(
            GLES30.GL_TEXTURE_2D, 0, GLES30.GL_DEPTH_COMPONENT24,
            size, size, 0, GLES30.GL_DEPTH_COMPONENT, GLES30.GL_UNSIGNED_INT, null
        )
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MIN_FILTER, GLES30.GL_NEAREST)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MAG_FILTER, GLES30.GL_NEAREST)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_S, GLES30.GL_CLAMP_TO_EDGE)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_T, GLES30.GL_CLAMP_TO_EDGE)

        GLES30.glGenFramebuffers(1, fboArr, 0)
        shadowFboId = fboArr[0]
        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, shadowFboId)
        GLES30.glFramebufferTexture2D(
            GLES30.GL_FRAMEBUFFER, GLES30.GL_DEPTH_ATTACHMENT,
            GLES30.GL_TEXTURE_2D, shadowDepthTexId, 0
        )
        GLES30.glDrawBuffers(1, IntBuffer.wrap(intArrayOf(GLES30.GL_NONE)))
        GLES30.glReadBuffer(GLES30.GL_NONE)

        val status = GLES30.glCheckFramebufferStatus(GLES30.GL_FRAMEBUFFER)
        shadowAvailable = (status == GLES30.GL_FRAMEBUFFER_COMPLETE)
        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, 0)
    }

    private fun disposeMapBatches() {
        for (b in mapBatches) b.geometry.dispose()
        mapBatches = emptyList()
    }

    private val playerBodySnap = FloatArray(7)
    private val playerBodyRoot = FloatArray(16)
    private val playerUpperRoot = FloatArray(16)

    private fun drawLocalPlayerBody(
        camYaw: Float,
        sliding: Boolean,
        grounded: Boolean,
        timeSec: Float,
        shadowPass: Boolean
    ) {
        val px = playerBodySnap[0]
        val py = playerBodySnap[1]
        val pz = playerBodySnap[2]
        val walkPhase = playerBodySnap[3]
        val walkWeight = playerBodySnap[4]
        val crouchAmount = playerBodySnap[5]
        val velY = playerBodySnap[6]

        // Camera forward on XZ is (-sin(camYaw), -cos(camYaw)); Operator +Z faces forward at yaw = camYaw + PI
        val fwdX = -kotlin.math.sin(camYaw)
        val fwdZ = -kotlin.math.cos(camYaw)
        // Offset body slightly behind eye plane when looking down so chest/legs appear naturally beneath you with zero clipping
        val backOff = when {
            shadowPass -> 0.08f
            sliding -> 0.04f
            else -> 0.19f + crouchAmount * 0.06f
        }

        Mat4.makeTranslation(playerBodyRoot, px - fwdX * backOff, py, pz - fwdZ * backOff)
        Mat4.rotateY(playerBodyRoot, camYaw + kotlin.math.PI.toFloat(), dc.tmpMat, dc.scratch)

        if (sliding) {
            Mat4.translate(playerBodyRoot, 0f, -0.34f, 0f)
            Mat4.rotateX(playerBodyRoot, -0.78f, dc.tmpMat, dc.scratch)
        } else {
            Mat4.translate(playerBodyRoot, 0f, -crouchAmount * 0.28f, 0f)
        }

        val heroStyle = OperatorVisualStyle(
            suitTex = tex.urbanCamo,
            vestTex = tex.molleVestBlue,
            headTex = tex.ghostMask,
            helmetR = 0.44f, helmetG = 0.50f, helmetB = 0.58f,
            accentR = 0.94f, accentG = 0.72f, accentB = 0.24f,
            hasNvg = true,
            vestTintR = 0.86f, vestTintG = 0.90f, vestTintB = 0.96f
        )
        val pose = OperatorRenderer.buildLocalPlayerBodyPose(
            sliding = sliding,
            grounded = grounded,
            walkPhase = walkPhase,
            walkWeight = walkWeight,
            crouchAmount = crouchAmount,
            velY = velY,
            timeSec = timeSec
        )
        OperatorRenderer.drawOperator(
            bodyRoot = playerBodyRoot,
            outUpperRoot = playerUpperRoot,
            style = heroStyle,
            pose = pose,
            prims = prims,
            tex = tex,
            pbr = pbrProg,
            shadowProg = if (shadowPass) shadowProg else null,
            dc = dc,
            shadowPass = shadowPass,
            // Shadow pass draws the FULL silhouette (head, helmet, backpack, arms);
            // Eye pass hides head/neck/backpack/3P-arms so nothing clips the camera or overlaps the GLB 1P hands.
            drawHeadAndNeck = shadowPass,
            drawArms = shadowPass,
            drawBackpack = shadowPass
        )
    }

    fun release() {
        disposeMapBatches()
        prims.dispose()
        tex.dispose()
        glbWeapons.values.forEach { it.dispose() }
        glbMelees.values.forEach { it.dispose() }
        GlbFpsHandsModel.dispose()
        mapProps.dispose()
        if (::skyProg.isInitialized) skyProg.dispose()
        if (::shadowProg.isInitialized) shadowProg.dispose()
        if (::pbrProg.isInitialized) pbrProg.dispose()
        if (::puddleProg.isInitialized) puddleProg.dispose()
        if (::unlitProg.isInitialized) unlitProg.dispose()
        if (shadowFboId != 0) GLES30.glDeleteFramebuffers(1, intArrayOf(shadowFboId), 0)
        if (shadowDepthTexId != 0) GLES30.glDeleteTextures(1, intArrayOf(shadowDepthTexId), 0)
    }

    private fun redF(rgb: Int): Float = ((rgb shr 16) and 0xFF) / 255f
    private fun greenF(rgb: Int): Float = ((rgb shr 8) and 0xFF) / 255f
    private fun blueF(rgb: Int): Float = (rgb and 0xFF) / 255f
}
