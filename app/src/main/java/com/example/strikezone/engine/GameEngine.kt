package com.example.strikezone.engine

import android.content.Context
import com.example.strikezone.audio.SoundEngine
import com.example.strikezone.model.BotDifficulty
import com.example.strikezone.model.GameConstants
import com.example.strikezone.model.GameMode
import com.example.strikezone.model.GamePhase
import com.example.strikezone.model.GameSettings
import com.example.strikezone.model.GraphicsQuality
import com.example.strikezone.model.HitmarkerEvent
import com.example.strikezone.model.HudControlId
import com.example.strikezone.model.HudControlPlacement
import com.example.strikezone.model.HudLayoutConfig
import com.example.strikezone.model.HudSnapshot
import com.example.strikezone.model.KillFeedEntry
import com.example.strikezone.model.LobbyUiState
import com.example.strikezone.model.LootKind
import com.example.strikezone.model.MapId
import com.example.strikezone.model.MeleeId
import com.example.strikezone.model.RadarEntity
import com.example.strikezone.model.ScoreboardEntry
import com.example.strikezone.model.SkinId
import com.example.strikezone.model.Team
import com.example.strikezone.model.UiBannerEvent
import com.example.strikezone.model.WeaponId
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

object GameEngine {
    val sound = SoundEngine()
    val botManager = BotManager()
    val supplyDrops = SupplyDropManager()
    val vfx = VFXManager()

    val simLock = Any()

    private var storage: GameStorage? = null
    private var initialized = false

    @Volatile
    var currentMap: MapBuildResult? = null
        private set

    @Volatile
    var mapRevision: Int = 0
        private set

    private val _phaseFlow = MutableStateFlow(GamePhase.LOBBY)
    val phaseFlow: StateFlow<GamePhase> = _phaseFlow.asStateFlow()

    private val _hudFlow = MutableStateFlow(HudSnapshot())
    val hudFlow: StateFlow<HudSnapshot> = _hudFlow.asStateFlow()

    private val _lobbyFlow = MutableStateFlow(LobbyUiState())
    val lobbyFlow: StateFlow<LobbyUiState> = _lobbyFlow.asStateFlow()

    private val _settingsFlow = MutableStateFlow(
        GameSettings(
            graphicsQuality = GraphicsQuality.HIGH,
            targetFps = 60,
            sensitivity = 4.8f,
            botDifficulty = BotDifficulty.NORMAL,
            autoAdsOnFire = false
        )
    )
    val settingsFlow: StateFlow<GameSettings> = _settingsFlow.asStateFlow()

    private val _hudLayoutFlow = MutableStateFlow(GameConstants.DEFAULT_HUD_LAYOUT)
    val hudLayoutFlow: StateFlow<HudLayoutConfig> = _hudLayoutFlow.asStateFlow()

    private val _mutedFlow = MutableStateFlow(false)
    val mutedFlow: StateFlow<Boolean> = _mutedFlow.asStateFlow()

    private val _scoreboardFlow = MutableStateFlow(false)
    val scoreboardFlow: StateFlow<Boolean> = _scoreboardFlow.asStateFlow()

    private val _hitmarkerFlow = MutableStateFlow<HitmarkerEvent?>(null)
    val hitmarkerFlow: StateFlow<HitmarkerEvent?> = _hitmarkerFlow.asStateFlow()

    private val _bannerFlow = MutableStateFlow<UiBannerEvent?>(null)
    val bannerFlow: StateFlow<UiBannerEvent?> = _bannerFlow.asStateFlow()

    private val _damageFlashFlow = MutableStateFlow(0)
    val damageFlashFlow: StateFlow<Int> = _damageFlashFlow.asStateFlow()

    private val _victoryFlow = MutableStateFlow<VictoryUiState?>(null)
    val victoryFlow: StateFlow<VictoryUiState?> = _victoryFlow.asStateFlow()

    // Core match & loadout state
    var gamePhase = GamePhase.LOBBY
        private set
    private var savedLoadoutWeapons: Pair<WeaponId, WeaponId> = WeaponId.M4A1 to WeaponId.AWP
    var loadoutWeapons: Pair<WeaponId, WeaponId> = WeaponId.M4A1 to WeaponId.AWP
        private set
    var activeLobbySlot: Int = 0
        private set
    var selectedWeapon: WeaponId = WeaponId.M4A1
        private set
    var selectedMelee: MeleeId = MeleeId.KNIFE
        private set
    var lobbyShowcaseMode: String = "gun"
        private set
    var selectedSkin: SkinId = SkinId.MATTE_BLACK
        private set
    var selectedMap: MapId = MapId.NUKETOWN
        private set
    var selectedMode: GameMode = GameMode.TDM
        private set
    var lobbyViewMode: String = "main"
        private set

    // Camera & Lobby showcase transforms
    val cameraPos = Vec3(22f, 7.5f, 0f)
    var cameraPitch = 0f
        private set
    var cameraYaw = 0f
        private set
    var cameraRoll = 0f
        private set
    var cameraFov = 72f
        private set

    var lobbyOrbitAngle = 0f
    var lobbyIdleTime = 0f
    var lobbyDragYaw = 0.14f
    var lobbyAnchorYaw = 0.14f
    var lobbyWeaponSpinY = 0f
    var lobbyWeaponBobY = 0f
    var playerShotSeq = 0
    var playerReloading = false
    var playerReloadProgress = 0f

    var viewModelState = ViewModelAnimState()
        private set

    // Player physics state
    private val playerPos = Vec3()
    private val prevPlayerPos = Vec3()
    private val playerVelocity = Vec3()
    private val airVel = Vec3()
    private var playerVelY = 0f
    private var isGrounded = true
    private var coyoteTimer = 0f
    private var jumpBufferTimer = 0f
    private var jumpTakeoffSpring = 0f
    private var isCrouching = false
    private var slideTimer = 0f
    private var slideCooldown = 0f
    private val slideDir = Vec3(0f, 0f, -1f)
    private var currentEyeHeight = GameConstants.PLAYER_EYE_HEIGHT
    private var yaw = 0f
    private var pitch = 0f
    private var recoilPitch = 0f
    private var recoilYaw = 0f
    private var cameraShake = 0f
    private var lookSwayX = 0f
    private var lookSwayY = 0f

    private var playerHealth = 100f
    private val playerMaxHealth = 100f
    private var playerAlive = true
    private var playerRespawnTimer = 0f
    private var playerKills = 0
    private var playerDeaths = 0
    private val playerName = "YOU (GHOST)"

    private var activeSlot = 0
    private var prevSlotBeforeMedkit = 0
    private var activeWeapon = WeaponId.M4A1
    private val ammoState = mutableMapOf<WeaponId, WeaponAmmoState>()
    private var medkitCount = 0
    private var isHealing = false
    private var healTimer = 0f
    private var nearbyCrate: SupplyCrate? = null
    private var nearbyLoot: GroundLootItem? = null

    private var fireCooldown = 0f
    private var isReloading = false
    private var reloadTimer = 0f
    private var shotgunReloadStage = 0
    private var shotgunStageTimer = 0f
    private var shotgunStageDuration = 0.24f
    private var shotgunInterruptToFire = false
    private var isSwapping = false
    private var swapTimer = 0f
    private val swapDuration = 0.68f
    private var swapTargetSlot = 0
    private var swapSwitched = false
    private var meleeAttackTimer = 0f
    private var meleeAttackDuration = 0.3f
    private var meleeAttackHeavy = false
    private var meleeHitEvaluated = false
    private var isAds = false
    private var autoAdsHoldTimer = 0f
    private var adsBlend = 0f
    private var weaponKickZ = 0f
    private var weaponKickRotX = 0f
    private var walkBobTime = 0f
    private var walkWeight = 0f
    private var sprintBlend = 0f
    private var isCurrentlySprinting = false
    private var lastStepSin = 0f
    private var landingDip = 0f
    var idleBreathTime = 0f
        private set
    private var playerStamina = 1f
    private var breathCooldown = 0f
    private var postSprintBreaths = 0
    private var heartbeatTimer = 0f
    private var deathElapsed = 0f
    private var deathStartEye = GameConstants.PLAYER_EYE_HEIGHT
    private var deathRollDir = 1

    // Dynamic Muzzle Light
    val muzzleLightPos = Vec3()
    var muzzleLightIntensity = 0f
    var muzzleLightMythic = false

    // Match tracking
    private var blueScore = 0
    private var redScore = 0
    private var timeRemaining = GameConstants.MATCH_DURATION_SECONDS
    private var killFeed = mutableListOf<KillFeedEntry>()
    private var killFeedSeq = 1
    private var eventSeq = 1

    // Input state
    private var touchMoveX = 0f
    private var touchMoveY = 0f
    private var firingHeld = false
    private var fireJustPressed = false
    private var fireJustReleased = false
    private var sniperAimPendingFire = false

    // FPS & HUD throttle
    private var fpsFrames = 0
    private var fpsAccum = 0f
    private var currentFps = 60
    private var hudThrottle = 0f

    // Reusable scratch vectors
    private val tmpForward = Vec3()
    private val tmpRight = Vec3()
    private val tmpUp = Vec3(0f, 1f, 0f)
    private val tmpTarget = Vec3()
    private val tmpRayDir = Vec3()
    private val tmpMuzzlePos = Vec3()
    private val tmpEjectPos = Vec3()
    private val tmpMapNormal = Vec3()
    private val tmpMagGrab = Vec3()
    private val piF = PI.toFloat()

    init {
        for (id in GameConstants.WEAPON_ORDER) {
            val cfg = GameConstants.WEAPONS.getValue(id)
            ammoState[id] = WeaponAmmoState(cfg.magSize, cfg.reserveAmmo)
        }
        loadMapInternal(selectedMap)
        publishLobbyUi()
        emitHud()
    }

    fun init(context: Context) {
        synchronized(simLock) {
            if (initialized) return
            initialized = true
            val appCtx = context.applicationContext
            sound.init(appCtx)
            val st = GameStorage(appCtx)
            storage = st

            val loadedSettings = st.loadSettings()
            _settingsFlow.value = loadedSettings
            botManager.setDifficulty(loadedSettings.botDifficulty)
            _hudLayoutFlow.value = st.loadHudLayout()

            val loadout = st.loadLoadoutState()
            savedLoadoutWeapons = loadout.slot0Weapon to loadout.slot1Weapon
            loadoutWeapons = savedLoadoutWeapons
            activeLobbySlot = loadout.activeLobbySlot
            selectedWeapon = loadout.selectedWeapon
            selectedMelee = loadout.selectedMelee
            lobbyShowcaseMode = loadout.lobbyShowcaseMode
            selectedSkin = loadout.selectedSkin
            if (selectedMap != loadout.selectedMap || currentMap == null) {
                selectedMap = loadout.selectedMap
                loadMapInternal(selectedMap)
            }
            selectedMode = loadout.selectedMode
            _mutedFlow.value = loadout.muted
            sound.setMuted(loadout.muted)
            activeWeapon = if (activeLobbySlot == 0) loadoutWeapons.first else loadoutWeapons.second

            publishLobbyUi()
            emitHud()
        }
    }

    fun getPlayerBasePos(): Vec3 = playerPos

    /**
     * Copies local player's grounded body animation snapshot into [out] (must be called under [simLock]).
     * Layout: [0]=x, [1]=y, [2]=z, [3]=walkPhase, [4]=walkWeight, [5]=crouchAmount, [6]=velY
     * Returns bitmask: bit0=alive, bit1=sliding, bit2=grounded, bit3=viewModelVisible
     */
    fun snapshotPlayerBody(out: FloatArray): Int {
        out[0] = playerPos.x
        out[1] = playerPos.y
        out[2] = playerPos.z
        out[3] = walkBobTime
        out[4] = walkWeight
        val standEye = GameConstants.PLAYER_EYE_HEIGHT
        val crouchEye = GameConstants.PLAYER_CROUCH_HEIGHT
        val denom = max(0.05f, standEye - crouchEye)
        out[5] = Math3D.clamp((standEye - currentEyeHeight) / denom, 0f, 1f)
        out[6] = playerVelY
        var flags = 0
        if (playerAlive) flags = flags or 1
        if (slideTimer > 0f) flags = flags or 2
        if (isGrounded) flags = flags or 4
        if (viewModelState.visible) flags = flags or 8
        return flags
    }

    // ==================== LOBBY & LOADOUT CONTROLS ====================

    fun setLobbySlot(slot: Int) {
        synchronized(simLock) {
            activeLobbySlot = if (slot == 1) 1 else 0
            lobbyShowcaseMode = "gun"
            selectedWeapon = if (activeLobbySlot == 0) loadoutWeapons.first else loadoutWeapons.second
            persistLoadoutState()
            publishLobbyUi()
        }
    }

    fun setLoadoutWeapon(weaponId: WeaponId, slot: Int = activeLobbySlot) {
        synchronized(simLock) {
            val targetSlot = if (slot == 1) 1 else 0
            val currentFirst = loadoutWeapons.first
            val currentSecond = loadoutWeapons.second
            loadoutWeapons = if (targetSlot == 0) {
                if (currentSecond == weaponId) weaponId to currentFirst else weaponId to currentSecond
            } else {
                if (currentFirst == weaponId) currentSecond to weaponId else currentFirst to weaponId
            }
            savedLoadoutWeapons = loadoutWeapons
            selectedWeapon = weaponId
            lobbyShowcaseMode = "gun"
            activeWeapon = if (activeLobbySlot == 0) loadoutWeapons.first else loadoutWeapons.second
            if (gamePhase != GamePhase.LOBBY) {
                switchToSlotInternal(targetSlot, true)
            }
            persistLoadoutState()
            publishLobbyUi()
            emitHud()
        }
    }

    fun setMelee(meleeId: MeleeId) {
        synchronized(simLock) {
            selectedMelee = meleeId
            lobbyShowcaseMode = "melee"
            if (gamePhase != GamePhase.LOBBY && activeSlot == 2) {
                switchToSlotInternal(2, true)
            }
            persistLoadoutState()
            publishLobbyUi()
            emitHud()
        }
    }

    fun setSkin(skinId: SkinId) {
        synchronized(simLock) {
            selectedSkin = skinId
            persistLoadoutState()
            publishLobbyUi()
        }
    }

    fun setMap(mapId: MapId) {
        synchronized(simLock) {
            if (selectedMap != mapId || currentMap == null) {
                selectedMap = mapId
                loadMapInternal(mapId)
            }
            persistLoadoutState()
            publishLobbyUi()
            emitHud()
        }
    }

    fun setMode(mode: GameMode) {
        synchronized(simLock) {
            selectedMode = mode
            persistLoadoutState()
            publishLobbyUi()
            emitHud()
        }
    }

    fun setLobbyViewMode(mode: String) {
        synchronized(simLock) {
            lobbyViewMode = if (mode == "loadout") "loadout" else "main"
            lobbyDragYaw = if (lobbyViewMode == "main") 0.14f else 0f
            lobbyAnchorYaw = lobbyDragYaw
            lobbyWeaponSpinY = 0f
            publishLobbyUi()
        }
    }

    fun addLobbyDragYaw(dx: Float) {
        synchronized(simLock) {
            if (gamePhase != GamePhase.LOBBY) return
            lobbyDragYaw += dx * 0.0085f
        }
    }

    fun toggleMute(): Boolean {
        synchronized(simLock) {
            val nowMuted = sound.toggleMute()
            _mutedFlow.value = nowMuted
            persistLoadoutState()
            return nowMuted
        }
    }

    fun toggleScoreboard(visible: Boolean? = null) {
        synchronized(simLock) {
            val next = visible ?: !_scoreboardFlow.value
            _scoreboardFlow.value = next
        }
    }

    // ==================== MATCH LIFECYCLE ====================

    fun deployMatch() {
        synchronized(simLock) {
            val map = currentMap ?: return
            sound.unlock()
            sound.start()
            sound.playDeploy()

            gamePhase = GamePhase.PLAYING
            _phaseFlow.value = GamePhase.PLAYING
            _scoreboardFlow.value = false
            _victoryFlow.value = null

            blueScore = 0
            redScore = 0
            playerKills = 0
            playerDeaths = 0
            timeRemaining = GameConstants.MATCH_DURATION_SECONDS
            killFeed.clear()
            vfx.clear()
            supplyDrops.reset()

            for (id in GameConstants.WEAPON_ORDER) {
                val cfg = GameConstants.WEAPONS.getValue(id)
                ammoState[id] = WeaponAmmoState(cfg.magSize, cfg.reserveAmmo)
            }
            medkitCount = 0
            isHealing = false
            healTimer = 0f
            autoAdsHoldTimer = 0f
            nearbyCrate = null
            nearbyLoot = null
            isSwapping = false
            isReloading = false
            shotgunReloadStage = 0
            shotgunStageTimer = 0f
            shotgunInterruptToFire = false
            meleeAttackTimer = 0f
            meleeHitEvaluated = false
            fireJustPressed = false
            fireJustReleased = false
            sniperAimPendingFire = false
            loadoutWeapons = savedLoadoutWeapons
            activeWeapon = loadoutWeapons.first

            if (selectedMode == GameMode.KNIVES) {
                prevSlotBeforeMedkit = 2
                switchToSlotInternal(2, true)
            } else {
                prevSlotBeforeMedkit = 0
                switchToSlotInternal(0, true)
            }

            spawnPlayer(map)
            botManager.spawnMatchBots(selectedMode, map, _settingsFlow.value.botDifficulty)
            updateViewModelState(0f)
            emitHud()
        }
    }

    fun pauseGame() {
        synchronized(simLock) {
            if (gamePhase != GamePhase.PLAYING) return
            gamePhase = GamePhase.PAUSED
            isAds = false
            autoAdsHoldTimer = 0f
            firingHeld = false
            fireJustPressed = false
            fireJustReleased = false
            sniperAimPendingFire = false
            touchMoveX = 0f
            touchMoveY = 0f
            _phaseFlow.value = GamePhase.PAUSED
            emitHud()
        }
    }

    fun resumeGame() {
        synchronized(simLock) {
            if (gamePhase != GamePhase.PAUSED) return
            gamePhase = GamePhase.PLAYING
            _phaseFlow.value = GamePhase.PLAYING
        }
    }

    fun returnToLobby() {
        synchronized(simLock) {
            gamePhase = GamePhase.LOBBY
            lobbyViewMode = "main"
            lobbyDragYaw = 0.14f
            lobbyAnchorYaw = lobbyDragYaw
            lobbyWeaponSpinY = 0f
            firingHeld = false
            fireJustPressed = false
            fireJustReleased = false
            sniperAimPendingFire = false
            touchMoveX = 0f
            touchMoveY = 0f
            _scoreboardFlow.value = false
            _victoryFlow.value = null
            _phaseFlow.value = GamePhase.LOBBY

            botManager.clear()
            supplyDrops.reset()
            vfx.clear()
            medkitCount = 0
            isHealing = false
            healTimer = 0f
            isAds = false
            autoAdsHoldTimer = 0f
            loadoutWeapons = savedLoadoutWeapons
            selectedWeapon = if (activeLobbySlot == 0) loadoutWeapons.first else loadoutWeapons.second
            activeWeapon = loadoutWeapons.first
            cameraFov = 72f
            viewModelState = viewModelState.copy(visible = false)
            publishLobbyUi()
            emitHud()
        }
    }

    // ==================== PLAYER INPUT HOOKS ====================

    fun setTouchMove(nx: Float, ny: Float) {
        synchronized(simLock) {
            touchMoveX = Math3D.clamp(nx, -1f, 1f)
            touchMoveY = Math3D.clamp(ny, -1f, 1f)
        }
    }

    fun addTouchLook(dx: Float, dy: Float) {
        synchronized(simLock) {
            if (gamePhase != GamePhase.PLAYING || !playerAlive) return
            val settings = _settingsFlow.value
            val effectiveAds = isAds || (settings.autoAdsOnFire && autoAdsHoldTimer > 0f)
            val zoomScale = if (effectiveAds) {
                if (activeWeapon == WeaponId.AWP) 0.36f else 0.65f
            } else 1.0f
            val sens = settings.sensitivity * 0.001f * 1.85f * zoomScale
            yaw -= dx * sens
            pitch = Math3D.clamp(pitch - dy * sens, -1.42f, 1.42f)
            val swayScale = if (effectiveAds) 0.25f else 1.0f
            lookSwayX = Math3D.clamp(lookSwayX - dx * sens * 0.12f * swayScale, -0.038f, 0.038f)
            lookSwayY = Math3D.clamp(lookSwayY + dy * sens * 0.1f * swayScale, -0.03f, 0.03f)
        }
    }

    fun setTouchFire(active: Boolean) {
        synchronized(simLock) {
            if (active && !firingHeld) {
                fireJustPressed = true
            } else if (!active && firingHeld) {
                fireJustReleased = true
            }
            firingHeld = active
        }
    }

    fun setTouchAds(active: Boolean) {
        synchronized(simLock) {
            if (gamePhase != GamePhase.PLAYING) return
            if (activeSlot == 2) {
                isAds = false
                if (active) triggerMeleeAttackInternal(true)
                return
            }
            if (activeSlot == 3) {
                isAds = false
                return
            }
            if (active && !isReloading) isAds = true else if (!active) isAds = false
        }
    }

    fun toggleTouchAds() {
        synchronized(simLock) {
            if (gamePhase != GamePhase.PLAYING) return
            if (activeSlot == 2) {
                isAds = false
                triggerMeleeAttackInternal(true)
                return
            }
            if (activeSlot == 3) {
                isAds = false
                return
            }
            isAds = !isAds
        }
    }

    fun triggerJump() {
        synchronized(simLock) {
            if (gamePhase == GamePhase.PLAYING && playerAlive) {
                jumpBufferTimer = 0.13f
            }
        }
    }

    fun triggerCrouchOrSlide() {
        synchronized(simLock) {
            if (gamePhase != GamePhase.PLAYING || !playerAlive) return
            val movingForward = touchMoveY < -0.35f
            val sprintingOrFast = touchMoveY < -0.75f
            if (isGrounded && slideTimer <= 0f && slideCooldown <= 0f && (sprintingOrFast || movingForward)) {
                slideTimer = GameConstants.PLAYER_SLIDE_DURATION
                slideCooldown = 0.72f
                isCrouching = false
                playerStamina = max(0f, playerStamina - 0.14f)
                val f = -touchMoveY
                val r = touchMoveX
                tmpForward.set(-sin(yaw), 0f, -cos(yaw))
                tmpRight.set(cos(yaw), 0f, -sin(yaw))
                slideDir.set(0f, 0f, 0f).addScaled(tmpForward, f).addScaled(tmpRight, r)
                if (slideDir.lengthSq() < 0.01f) slideDir.copyFrom(tmpForward) else slideDir.normalize()
                val wetLevel = currentMap?.getWaterLevelAt(playerPos.x, playerPos.y, playerPos.z) ?: 0
                sound.playSlide(wetLevel)
                if (wetLevel > 0) {
                    vfx.spawnWaterRipple(playerPos.x, playerPos.y, playerPos.z, countDroplets = if (wetLevel >= 2) 10 else 4, strength = 1.15f)
                }
                return
            }
            isCrouching = !isCrouching
        }
    }

    fun triggerReload() {
        synchronized(simLock) {
            triggerReloadInternal()
        }
    }

    fun triggerInteract() {
        synchronized(simLock) {
            val map = currentMap ?: return
            if (gamePhase != GamePhase.PLAYING || !playerAlive) return
            val crate = nearbyCrate
            if (crate != null) {
                supplyDrops.openCrate(crate, map, selectedMode, loadoutWeapons, sound)
                nearbyCrate = null
                emitBanner("SUPPLY CRATE OPENED!", 0, true)
                emitHud()
                return
            }
            val loot = nearbyLoot
            if (loot != null) {
                pickupLootInternal(loot)
                nearbyLoot = null
                emitHud()
            }
        }
    }

    fun triggerHeal() {
        synchronized(simLock) {
            if (gamePhase != GamePhase.PLAYING || !playerAlive || medkitCount <= 0 || isHealing) return
            if (playerHealth >= playerMaxHealth) {
                emitBanner("HEALTH ALREADY FULL (100 HP)", 0, false)
                return
            }
            if (activeSlot != 3) {
                switchToSlotInternal(3, true)
            }
            isHealing = true
            healTimer = GameConstants.MEDKIT_USE_DURATION
            isAds = false
            autoAdsHoldTimer = 0f
            sniperAimPendingFire = false
            sound.playMedkitHeal()
            emitHud()
        }
    }

    fun switchToSlot(slot: Int, immediate: Boolean = false) {
        synchronized(simLock) {
            switchToSlotInternal(slot, immediate)
            emitHud()
        }
    }

    // ==================== SETTINGS & HUD LAYOUT PERSISTENCE ====================

    fun updateSettings(
        graphicsQuality: GraphicsQuality? = null,
        targetFps: Int? = null,
        sensitivity: Float? = null,
        botDifficulty: BotDifficulty? = null,
        autoAdsOnFire: Boolean? = null
    ) {
        synchronized(simLock) {
            val cur = _settingsFlow.value
            val next = GameSettings(
                graphicsQuality = graphicsQuality ?: cur.graphicsQuality,
                targetFps = targetFps ?: cur.targetFps,
                sensitivity = if (sensitivity != null) Math3D.clamp(sensitivity, 1f, 10f) else cur.sensitivity,
                botDifficulty = botDifficulty ?: cur.botDifficulty,
                autoAdsOnFire = autoAdsOnFire ?: cur.autoAdsOnFire
            )
            _settingsFlow.value = next
            if (botDifficulty != null) {
                botManager.setDifficulty(botDifficulty)
            }
            storage?.saveSettings(next)
        }
    }

    fun setHudLayout(layout: HudLayoutConfig) {
        synchronized(simLock) {
            val sanitized = mutableMapOf<HudControlId, HudControlPlacement>()
            for (id in HudControlId.entries) {
                val p = layout[id] ?: GameConstants.DEFAULT_HUD_LAYOUT.getValue(id)
                sanitized[id] = HudControlPlacement(
                    xPct = Math3D.clamp(p.xPct, 4f, 96f),
                    yPct = Math3D.clamp(p.yPct, 8f, 95f),
                    scale = Math3D.clamp(p.scale, 0.65f, 1.5f)
                )
            }
            _hudLayoutFlow.value = sanitized
            storage?.saveHudLayout(sanitized)
        }
    }

    fun resetHudLayout(): HudLayoutConfig {
        synchronized(simLock) {
            val fresh = GameConstants.DEFAULT_HUD_LAYOUT.mapValues { it.value.copy() }
            _hudLayoutFlow.value = fresh
            storage?.saveHudLayout(fresh)
            return fresh
        }
    }

    // ==================== SIMULATION STEP ====================

    fun stepSimulation(rawDt: Float) {
        synchronized(simLock) {
            val dt = Math3D.clamp(rawDt, 0.001f, 0.05f)
            fpsFrames++
            fpsAccum += rawDt
            if (fpsAccum >= 0.4f) {
                currentFps = (fpsFrames / max(0.01f, fpsAccum)).roundToInt()
                fpsFrames = 0
                fpsAccum = 0f
            }

            if (gamePhase == GamePhase.LOBBY) {
                updateLobby(dt)
                return
            }
            if (gamePhase != GamePhase.PLAYING) {
                return
            }

            timeRemaining = max(0f, timeRemaining - dt)
            if (timeRemaining <= 0f) {
                finishMatchInternal()
                return
            }

            if (!playerAlive) {
                playerVelocity.set(0f, 0f, 0f)
                updatePlayerDeath(dt)
                playerRespawnTimer -= dt
                val m = currentMap
                if (playerRespawnTimer <= 0f && m != null) {
                    spawnPlayer(m)
                }
            } else {
                prevPlayerPos.copyFrom(playerPos)
                updatePlayerMovement(dt)
                if (dt > 0.001f) {
                    playerVelocity.set(
                        (playerPos.x - prevPlayerPos.x) / dt,
                        0f,
                        (playerPos.z - prevPlayerPos.z) / dt
                    )
                }
                updateWeaponSystem(dt)
            }

            val map = currentMap
            if (map != null) {
                supplyDrops.update(dt, map, sound) { msg ->
                    emitBanner(msg, 0, true)
                }

                if (playerAlive) {
                    nearbyCrate = supplyDrops.getNearestUnopenedCrate(playerPos, 3.2f)
                    nearbyLoot = supplyDrops.getNearestLoot(playerPos, 2.2f)

                    val loot = nearbyLoot
                    if (loot != null && nearbyCrate == null) {
                        val dx = loot.position.x - playerPos.x
                        val dz = loot.position.z - playerPos.z
                        if (dx * dx + dz * dz < 1.55f * 1.55f) {
                            if (loot.kind == LootKind.MEDKIT && medkitCount < GameConstants.MAX_MEDKITS) {
                                pickupLootInternal(loot)
                                nearbyLoot = null
                            } else if (selectedMode != GameMode.KNIVES &&
                                loot.kind == LootKind.AMMO &&
                                loot.weaponId != null &&
                                (loadoutWeapons.first == loot.weaponId || loadoutWeapons.second == loot.weaponId)
                            ) {
                                pickupLootInternal(loot)
                                nearbyLoot = null
                            }
                        }
                    }
                } else {
                    nearbyCrate = null
                    nearbyLoot = null
                }

                val isTeamMode = selectedMode == GameMode.TDM || selectedMode == GameMode.KNIVES
                val playerTeam = if (isTeamMode) Team.BLUE else Team.FFA
                tmpTarget.set(playerPos.x, playerPos.y + currentEyeHeight, playerPos.z)
                botManager.update(
                    dt = dt,
                    map = map,
                    playerBasePos = playerPos,
                    playerEyePos = tmpTarget,
                    playerEyeHeight = currentEyeHeight,
                    playerYaw = yaw,
                    playerVelocity = playerVelocity,
                    playerAlive = playerAlive,
                    playerTeam = playerTeam,
                    mode = selectedMode,
                    playerLoadout = loadoutWeapons,
                    supplyDrops = supplyDrops,
                    vfx = vfx,
                    sound = sound,
                    onDamagePlayer = { dmg, attacker, headshot -> applyPlayerDamage(dmg, attacker, headshot) },
                    onBotKilledBot = { killer, victim, headshot -> handleBotKilledBot(killer, victim, headshot) }
                )
            }

            vfx.update(dt) {
                if (playerAlive && activeSlot < 2) {
                    sound.playCasingClink()
                }
            }
            if (muzzleLightIntensity > 0f) {
                muzzleLightIntensity = max(0f, muzzleLightIntensity - dt * 14f)
            }

            val nowMs = System.currentTimeMillis()
            if (killFeed.isNotEmpty() && nowMs - killFeed[0].timestampMs > 6500L) {
                killFeed = killFeed.filter { nowMs - it.timestampMs <= 6500L }.toMutableList()
            }

            hudThrottle += dt
            if (hudThrottle >= 0.05f) {
                hudThrottle = 0f
                emitHud()
            }
        }
    }

    // ==================== INTERNAL GAMEPLAY IMPLEMENTATION ====================

    private fun loadMapInternal(mapId: MapId) {
        currentMap = MapData.buildMap(mapId)
        mapRevision++
    }

    private fun publishLobbyUi() {
        _lobbyFlow.value = LobbyUiState(
            selectedWeapon = selectedWeapon,
            loadoutWeapons = loadoutWeapons,
            editingLoadoutSlot = activeLobbySlot,
            selectedMelee = selectedMelee,
            selectedSkin = selectedSkin,
            selectedMap = selectedMap,
            selectedMode = selectedMode,
            lobbyViewMode = lobbyViewMode,
            lobbyShowcaseMode = lobbyShowcaseMode
        )
    }

    private fun persistLoadoutState() {
        storage?.saveLoadoutState(
            SavedLoadoutData(
                slot0Weapon = savedLoadoutWeapons.first,
                slot1Weapon = savedLoadoutWeapons.second,
                activeLobbySlot = activeLobbySlot,
                selectedWeapon = selectedWeapon,
                selectedMelee = selectedMelee,
                lobbyShowcaseMode = lobbyShowcaseMode,
                selectedSkin = selectedSkin,
                selectedMap = selectedMap,
                selectedMode = selectedMode,
                muted = _mutedFlow.value
            )
        )
    }

    private fun emitBanner(text: String, points: Int, highlight: Boolean) {
        _bannerFlow.value = UiBannerEvent(eventSeq++, text, points, highlight)
    }

    private fun emitHitmarker(headshot: Boolean, killed: Boolean) {
        _hitmarkerFlow.value = HitmarkerEvent(eventSeq++, headshot, killed)
    }

    private fun updateLobby(dt: Float) {
        lobbyOrbitAngle += dt * 0.14f
        lobbyIdleTime += dt
        val radius = 22f
        val camX = cos(lobbyOrbitAngle) * radius
        val camY = 7.5f
        val camZ = sin(lobbyOrbitAngle) * radius
        cameraPos.set(camX, camY, camZ)

        val dx = -camX
        val dy = 2.2f - camY
        val dz = -camZ
        val horiz = hypot(dx, dz)
        cameraYaw = atan2(-dx, -dz)
        cameraPitch = atan2(dy, max(0.001f, horiz))
        cameraRoll = 0f
        cameraFov = 72f

        lobbyAnchorYaw = Math3D.damp(lobbyAnchorYaw, lobbyDragYaw, 10f, dt)
        if (lobbyViewMode == "main") {
            lobbyWeaponSpinY = 0f
            lobbyWeaponBobY = 0f
        } else {
            lobbyWeaponSpinY += dt * 0.55f
            lobbyWeaponBobY = sin(lobbyIdleTime * 2.1f) * 0.015f
        }
    }

    private fun spawnPlayer(map: MapBuildResult) {
        val isTeamMode = selectedMode == GameMode.TDM || selectedMode == GameMode.KNIVES
        val pool = if (isTeamMode) map.blueSpawns else map.ffaSpawns
        val spawn = pool[Random.nextInt(pool.size)]
        playerPos.copyFrom(spawn)
        prevPlayerPos.copyFrom(spawn)
        playerVelocity.set(0f, 0f, 0f)
        airVel.set(0f, 0f, 0f)
        playerVelY = 0f
        isGrounded = true
        coyoteTimer = 0f
        jumpBufferTimer = 0f
        jumpTakeoffSpring = 0f
        isCrouching = false
        slideTimer = 0f
        walkWeight = 0f
        sprintBlend = 0f
        adsBlend = 0f
        autoAdsHoldTimer = 0f
        isHealing = false
        healTimer = 0f
        cameraRoll = 0f
        landingDip = 0f
        deathElapsed = 0f
        currentEyeHeight = GameConstants.PLAYER_EYE_HEIGHT
        cameraFov = 72f
        playerHealth = playerMaxHealth
        playerStamina = 1f
        breathCooldown = 0f
        postSprintBreaths = 0
        heartbeatTimer = 0f
        muzzleLightIntensity = 0f
        playerAlive = true
        yaw = if (spawn.x < 0f) -piF / 2f else piF / 2f
        pitch = 0f
        recoilPitch = 0f
        recoilYaw = 0f
        lookSwayX = 0f
        lookSwayY = 0f
        cameraPos.set(playerPos.x, playerPos.y + currentEyeHeight, playerPos.z)
        cameraPitch = pitch
        cameraYaw = yaw
    }

    private fun updatePlayerDeath(dt: Float) {
        deathElapsed += dt
        val t = min(1f, deathElapsed / 0.56f)
        val ease = 1f - (1f - t).pow(2.5f)
        val bounce = if (t > 0.7f) sin(((t - 0.7f) / 0.3f) * piF) * 0.07f else 0f

        currentEyeHeight = Math3D.lerp(deathStartEye, GameConstants.PLAYER_DEATH_EYE_HEIGHT, ease) + bounce
        cameraShake = Math3D.damp(cameraShake, 0f, 10f, dt)
        cameraPos.set(playerPos.x, playerPos.y + currentEyeHeight, playerPos.z)
        cameraPitch = Math3D.clamp(pitch + 0.36f * ease, -1.48f, 1.48f)
        cameraYaw = yaw + deathRollDir * 0.22f * ease
        cameraRoll = deathRollDir * 0.88f * ease
        cameraFov = Math3D.damp(cameraFov, 72f, 8f, dt)

        viewModelState = viewModelState.copy(
            visible = true,
            posY = -0.45f * ease,
            rotX = 0.45f * ease,
            rotZ = deathRollDir * 0.75f * ease
        )
    }

    private fun updatePlayerMovement(dt: Float) {
        val map = currentMap ?: return
        if (slideCooldown > 0f) slideCooldown -= dt
        if (coyoteTimer > 0f) coyoteTimer = max(0f, coyoteTimer - dt)
        if (jumpBufferTimer > 0f) jumpBufferTimer = max(0f, jumpBufferTimer - dt)

        val moveSpeedMult = when (activeSlot) {
            2 -> GameConstants.MELEES.getValue(selectedMelee).moveSpeedMult
            3 -> 1.12f
            else -> GameConstants.WEAPONS.getValue(activeWeapon).moveSpeedMult
        }

        var sliding = slideTimer > 0f
        val sprinting = !sliding && !isCrouching && touchMoveY < -0.75f
        isCurrentlySprinting = sprinting

        var inputF = -touchMoveY
        var inputR = touchMoveX
        val len = hypot(inputF, inputR)
        if (len > 1f) {
            inputF /= len
            inputR /= len
        }

        tmpForward.set(-sin(yaw), 0f, -cos(yaw))
        tmpRight.set(cos(yaw), 0f, -sin(yaw))

        val baseSpeed = when {
            isCrouching -> GameConstants.PLAYER_CROUCH_SPEED
            sprinting -> GameConstants.PLAYER_SPRINT_SPEED
            else -> GameConstants.PLAYER_WALK_SPEED
        }
        val effectiveAds = isAds || (_settingsFlow.value.autoAdsOnFire && autoAdsHoldTimer > 0f)
        val groundSpeed = baseSpeed * moveSpeedMult * (if (effectiveAds) 0.78f else 1.0f)

        if (jumpBufferTimer > 0f && (isGrounded || coyoteTimer > 0f)) {
            jumpBufferTimer = 0f
            coyoteTimer = 0f
            playerVelY = GameConstants.PLAYER_JUMP_VELOCITY
            isGrounded = false
            isCrouching = false
            jumpTakeoffSpring = -0.058f
            playerStamina = max(0f, playerStamina - 0.1f)
            sound.playJumpTakeoff()

            if (sliding) {
                val t = max(0f, slideTimer / GameConstants.PLAYER_SLIDE_DURATION)
                val slideSpeed = Math3D.lerp(
                    GameConstants.PLAYER_WALK_SPEED * 0.9f,
                    GameConstants.PLAYER_SLIDE_SPEED,
                    t * t
                )
                airVel.set(slideDir.x * slideSpeed * 0.94f, 0f, slideDir.z * slideSpeed * 0.94f)
                slideTimer = 0f
                sliding = false
            } else {
                airVel.set(0f, 0f, 0f)
                    .addScaled(tmpForward, inputF * groundSpeed)
                    .addScaled(tmpRight, inputR * groundSpeed)
            }
        }

        if (sliding) {
            slideTimer -= dt
            val t = max(0f, slideTimer / GameConstants.PLAYER_SLIDE_DURATION)
            val slideSpeed = Math3D.lerp(
                GameConstants.PLAYER_WALK_SPEED * 0.9f,
                GameConstants.PLAYER_SLIDE_SPEED,
                t * t
            )
            playerPos.addScaled(slideDir, slideSpeed * dt)
            playerPos.addScaled(tmpRight, inputR * 2.2f * dt)
        } else if (isGrounded) {
            playerPos.addScaled(tmpForward, inputF * groundSpeed * dt)
            playerPos.addScaled(tmpRight, inputR * groundSpeed * dt)
            airVel.set(0f, 0f, 0f)
                .addScaled(tmpForward, inputF * groundSpeed)
                .addScaled(tmpRight, inputR * groundSpeed)
        } else {
            val drag = exp(-1.15f * dt)
            airVel.x *= drag
            airVel.z *= drag
            tmpTarget.set(0f, 0f, 0f).addScaled(tmpForward, inputF).addScaled(tmpRight, inputR)
            if (tmpTarget.lengthSq() > 0.001f) {
                tmpTarget.normalize()
                val curAirLen = airVel.length()
                val maxAirSpeed = max(GameConstants.PLAYER_SPRINT_SPEED * 1.12f, curAirLen)
                airVel.addScaled(tmpTarget, 13.5f * dt)
                val newLen = airVel.length()
                if (newLen > maxAirSpeed && newLen > 1e-4f) {
                    val s = maxAirSpeed / newLen
                    airVel.x *= s
                    airVel.y *= s
                    airVel.z *= s
                }
            }
            playerPos.addScaled(airVel, dt)
        }

        val wasGrounded = isGrounded
        val prevVelY = playerVelY
        playerVelY -= GameConstants.GRAVITY * dt
        playerPos.y += playerVelY * dt

        val bodyH = when {
            sliding -> GameConstants.PLAYER_SLIDE_HEIGHT + 0.25f
            isCrouching -> GameConstants.PLAYER_CROUCH_HEIGHT + 0.25f
            else -> GameConstants.PLAYER_EYE_HEIGHT + 0.15f
        }
        val groundY = Math3D.resolveCircleMovement(
            playerPos, GameConstants.PLAYER_RADIUS, bodyH, map.colliders, map.worldBounds
        )
        if (playerPos.y <= groundY) {
            playerPos.y = groundY
            playerVelY = 0f
            isGrounded = true
            coyoteTimer = 0.12f
            if (!wasGrounded && prevVelY < -3.0f) {
                val impactSpeed = abs(prevVelY)
                landingDip = -min(0.16f, impactSpeed * 0.016f)
                val wetLevel = map.getWaterLevelAt(playerPos.x, playerPos.y, playerPos.z)
                sound.playLandImpact(impactSpeed, wetLevel)
                if (wetLevel > 0) {
                    val str = (impactSpeed / 7f).coerceIn(0.8f, 1.55f)
                    vfx.spawnWaterRipple(playerPos.x, playerPos.y, playerPos.z, countDroplets = if (wetLevel >= 2) 12 else 5, strength = str)
                }
            }
        } else {
            isGrounded = false
        }

        landingDip = Math3D.damp(landingDip, 0f, 12f, dt)
        jumpTakeoffSpring = Math3D.damp(jumpTakeoffSpring, 0f, 15f, dt)

        val targetEye = when {
            sliding -> GameConstants.PLAYER_SLIDE_HEIGHT
            isCrouching -> GameConstants.PLAYER_CROUCH_HEIGHT
            else -> GameConstants.PLAYER_EYE_HEIGHT
        }
        currentEyeHeight = Math3D.damp(currentEyeHeight, targetEye, 16f, dt)

        recoilPitch = Math3D.damp(recoilPitch, 0f, 12f, dt)
        recoilYaw = Math3D.damp(recoilYaw, 0f, 12f, dt)
        cameraShake = Math3D.damp(cameraShake, 0f, 16f, dt)

        val moving = len > 0.1f && isGrounded && !sliding
        walkWeight = Math3D.damp(walkWeight, if (moving) 1f else 0f, 11f, dt)
        idleBreathTime += dt

        if (sprinting && moving) {
            playerStamina = max(0f, playerStamina - dt * 0.2f)
            if (playerStamina < 0.55f) postSprintBreaths = max(postSprintBreaths, 2)
        } else {
            val recoverRate = if (moving) 0.14f else 0.24f
            playerStamina = min(1f, playerStamina + dt * recoverRate)
        }

        if (breathCooldown > 0f) breathCooldown -= dt
        if (breathCooldown <= 0f) {
            if (playerStamina < 0.28f || (playerHealth < 35f && (sprinting || moving))) {
                sound.playPlayerBreath(true, 0.58f)
                breathCooldown = 0.78f
            } else if ((sprinting && playerStamina < 0.72f) || postSprintBreaths > 0) {
                sound.playPlayerBreath(playerStamina < 0.45f, 0.44f)
                if (!sprinting && postSprintBreaths > 0) postSprintBreaths--
                breathCooldown = 0.92f
            }
        }

        if (playerHealth < 35f && playerAlive) {
            heartbeatTimer -= dt
            if (heartbeatTimer <= 0f) {
                val urgency = (35f - playerHealth) / 35f
                sound.playLowHpHeartbeat(0.45f + urgency * 0.35f)
                heartbeatTimer = Math3D.lerp(1.05f, 0.58f, urgency)
            }
        } else {
            heartbeatTimer = 0f
        }

        if (moving) {
            val strideFreq = if (sprinting) 13.8f else if (isCrouching) 7.6f else 10.0f
            walkBobTime += dt * strideFreq
            val stepSin = sin(walkBobTime)
            if ((lastStepSin < 0f && stepSin >= 0f) || (lastStepSin > 0f && stepSin <= 0f)) {
                val wetLevel = map.getWaterLevelAt(playerPos.x, playerPos.y, playerPos.z)
                sound.playFootstep(sprinting, wetLevel)
                if (wetLevel >= 2) {
                    vfx.spawnWaterRipple(
                        playerPos.x, playerPos.y, playerPos.z,
                        countDroplets = if (sprinting) 7 else 4,
                        strength = if (sprinting) 1.05f else 0.72f
                    )
                } else if (wetLevel == 1 && sprinting) {
                    vfx.spawnWaterRipple(playerPos.x, playerPos.y, playerPos.z, countDroplets = 2, strength = 0.55f)
                }
            }
            lastStepSin = stepSin
        }

        val bobAtten = walkWeight * (1f - adsBlend * 0.82f)
        val bobVertAmp = if (sprinting) 0.095f else if (isCrouching) 0.038f else 0.064f
        val bobVert = (abs(sin(walkBobTime)) - 0.5f) * bobVertAmp * bobAtten
        val bobHoriz = cos(walkBobTime) * (if (sprinting) 0.044f else 0.024f) * bobAtten
        val stepRoll = sin(walkBobTime) * (if (sprinting) 0.017f else 0.0085f) * bobAtten
        val stepPitch = cos(walkBobTime * 2f) * (if (sprinting) 0.0085f else 0.004f) * bobAtten
        val strafeRoll = -inputR * 0.016f * (1f - adsBlend * 0.65f)

        val targetRoll = if (sliding) -0.075f else stepRoll + strafeRoll
        cameraRoll = Math3D.damp(cameraRoll, targetRoll, 14f, dt)

        val shakeX = (Random.nextFloat() - 0.5f) * cameraShake
        val shakeY = (Random.nextFloat() - 0.5f) * cameraShake

        cameraPos.set(
            playerPos.x + tmpRight.x * bobHoriz,
            playerPos.y + currentEyeHeight + landingDip + jumpTakeoffSpring + bobVert,
            playerPos.z + tmpRight.z * bobHoriz
        )
        cameraPitch = Math3D.clamp(pitch + recoilPitch + stepPitch + shakeY, -1.48f, 1.48f)
        cameraYaw = yaw + recoilYaw + shakeX
    }

    private fun updateWeaponSystem(dt: Float) {
        if (isSwapping) {
            swapTimer -= dt
            val swapProgress = Math3D.clamp(1f - swapTimer / swapDuration, 0f, 1f)
            if (swapProgress >= 0.34f && !swapSwitched) {
                swapSwitched = true
                activeSlot = swapTargetSlot
                if (activeSlot == 0 || activeSlot == 1) {
                    activeWeapon = if (activeSlot == 0) loadoutWeapons.first else loadoutWeapons.second
                }
                sound.playWeaponEquip()
            }
            if (swapTimer <= 0f) {
                isSwapping = false
                swapTimer = 0f
            }
        }

        if (fireCooldown > 0f) fireCooldown -= dt

        if (activeSlot == 3) {
            isAds = false
            autoAdsHoldTimer = 0f
            sniperAimPendingFire = false
            fireJustReleased = false
            adsBlend = Math3D.damp(adsBlend, 0f, 14f, dt)
            cameraFov = Math3D.damp(cameraFov, 72f, 12f, dt)

            if (fireJustPressed) {
                fireJustPressed = false
                if (!isHealing && medkitCount > 0 && playerHealth < playerMaxHealth) {
                    isHealing = true
                    healTimer = GameConstants.MEDKIT_USE_DURATION
                    sound.playMedkitHeal()
                } else if (playerHealth >= playerMaxHealth) {
                    emitBanner("HEALTH ALREADY FULL (100 HP)", 0, false)
                }
            }

            if (isHealing) {
                healTimer -= dt
                if (healTimer <= 0f) {
                    isHealing = false
                    healTimer = 0f
                    playerHealth = min(playerMaxHealth, playerHealth + GameConstants.MEDKIT_HEAL_AMOUNT)
                    medkitCount = max(0, medkitCount - 1)
                    sound.playLootPickup()
                    emitBanner("RESTORED +${GameConstants.MEDKIT_HEAL_AMOUNT.roundToInt()} HP", 0, true)
                    if (medkitCount <= 0) {
                        val backSlot = if (selectedMode == GameMode.KNIVES) 2 else prevSlotBeforeMedkit
                        switchToSlotInternal(backSlot, false)
                    }
                }
            }

            updateViewModelState(dt)
            return
        }

        if (activeSlot == 2) {
            isAds = false
            autoAdsHoldTimer = 0f
            sniperAimPendingFire = false
            adsBlend = Math3D.damp(adsBlend, 0f, 14f, dt)
            cameraFov = Math3D.damp(cameraFov, 72f, 12f, dt)
            weaponKickZ = Math3D.damp(weaponKickZ, 0f, 16f, dt)
            weaponKickRotX = Math3D.damp(weaponKickRotX, 0f, 14f, dt)

            val wantsLightSwing = fireJustPressed || firingHeld
            fireJustPressed = false
            fireJustReleased = false
            if (wantsLightSwing && !isSwapping && fireCooldown <= 0f && meleeAttackTimer <= 0f) {
                triggerMeleeAttackInternal(false)
            }

            if (meleeAttackTimer > 0f) {
                meleeAttackTimer -= dt
                val swingP = Math3D.clamp(1f - meleeAttackTimer / max(0.01f, meleeAttackDuration), 0f, 1f)
                if (swingP >= 0.28f && !meleeHitEvaluated) {
                    meleeHitEvaluated = true
                    evaluateMeleeHit()
                }
                if (meleeAttackTimer <= 0f) meleeAttackTimer = 0f
            }

            val wantsTacSprint = isCurrentlySprinting && walkWeight > 0.35f && !isSwapping && meleeAttackTimer <= 0f
            sprintBlend = Math3D.damp(sprintBlend, if (wantsTacSprint) 1f else 0f, 10f, dt)
            updateViewModelState(dt)
            return
        }

        val cfg = GameConstants.WEAPONS.getValue(activeWeapon)
        val ammo = ammoState.getValue(activeWeapon)
        val settings = _settingsFlow.value

        val justPressed = fireJustPressed
        val justReleased = fireJustReleased
        fireJustPressed = false
        fireJustReleased = false

        val isSniperReleaseMode = cfg.isSniperScope && settings.autoAdsOnFire
        if (!isSniperReleaseMode) sniperAimPendingFire = false
        val wantsFire = if (isSniperReleaseMode) false else if (cfg.automatic) firingHeld else justPressed

        if (isReloading) {
            if (activeWeapon == WeaponId.SHOTGUN) {
                if ((wantsFire || firingHeld) && ammo.mag > 0 && shotgunReloadStage < 3) {
                    shotgunInterruptToFire = true
                    if (shotgunReloadStage == 1) {
                        shotgunReloadStage = 3
                        shotgunStageDuration = 0.2f
                        shotgunStageTimer = 0.2f
                    }
                }
                shotgunStageTimer -= dt
                if (shotgunStageTimer <= 0f) {
                    if (shotgunReloadStage == 1) {
                        shotgunReloadStage = 2
                        shotgunStageDuration = 0.36f
                        shotgunStageTimer = 0.36f
                        sound.playShotgunShellInsert()
                    } else if (shotgunReloadStage == 2) {
                        if (ammo.mag < cfg.magSize && ammo.reserve > 0) {
                            ammo.mag++
                            ammo.reserve--
                        }
                        if (shotgunInterruptToFire || ammo.mag >= cfg.magSize || ammo.reserve <= 0) {
                            shotgunReloadStage = 3
                            shotgunStageDuration = 0.4f
                            shotgunStageTimer = 0.4f
                            sound.playShotgunPump()
                        } else {
                            shotgunStageDuration = 0.36f
                            shotgunStageTimer = 0.36f
                            sound.playShotgunShellInsert()
                        }
                    } else {
                        isReloading = false
                        shotgunReloadStage = 0
                        shotgunStageTimer = 0f
                        reloadTimer = 0f
                        if (shotgunInterruptToFire && ammo.mag > 0) {
                            shotgunInterruptToFire = false
                            firePlayerWeapon(false)
                        }
                        shotgunInterruptToFire = false
                    }
                }
            } else {
                reloadTimer -= dt
                if (reloadTimer <= 0f) {
                    val needed = cfg.magSize - ammo.mag
                    val transfer = min(needed, ammo.reserve)
                    ammo.mag += transfer
                    ammo.reserve -= transfer
                    isReloading = false
                }
            }
        }

        if (isSniperReleaseMode) {
            if (justPressed && !isReloading && !isSwapping) {
                if (ammo.mag > 0) {
                    sniperAimPendingFire = true
                    autoAdsHoldTimer = 0.2f
                } else if (fireCooldown <= 0f) {
                    fireCooldown = 0.35f
                    sound.playEmptyClick()
                    if (ammo.reserve > 0) triggerReloadInternal()
                }
            }
            if (sniperAimPendingFire && firingHeld && !isReloading && !isSwapping) {
                autoAdsHoldTimer = 0.2f
            }
            if (justReleased && sniperAimPendingFire) {
                sniperAimPendingFire = false
                if (!isReloading && !isSwapping && fireCooldown <= 0f) {
                    if (ammo.mag > 0) {
                        autoAdsHoldTimer = 0.24f
                        firePlayerWeapon(isAds || adsBlend >= 0.35f)
                    } else {
                        fireCooldown = 0.35f
                        sound.playEmptyClick()
                        if (ammo.reserve > 0) triggerReloadInternal()
                    }
                }
            }
        } else if (settings.autoAdsOnFire && !isReloading && !isSwapping) {
            if (wantsFire || (firingHeld && !cfg.automatic)) {
                autoAdsHoldTimer = if (cfg.automatic) 0.16f else 0.34f
            }
        }
        if (autoAdsHoldTimer > 0f) autoAdsHoldTimer = max(0f, autoAdsHoldTimer - dt)

        val allowAds = (isAds || (settings.autoAdsOnFire && autoAdsHoldTimer > 0f)) && !isReloading && !isSwapping

        if (!isSniperReleaseMode && wantsFire && !isReloading && !isSwapping && fireCooldown <= 0f) {
            if (ammo.mag > 0) {
                firePlayerWeapon(allowAds)
            } else {
                fireCooldown = 0.35f
                sound.playEmptyClick()
                if (ammo.reserve > 0) triggerReloadInternal()
            }
        }

        adsBlend = Math3D.damp(adsBlend, if (allowAds) 1f else 0f, cfg.adsSpeed, dt)
        val adsEase = adsBlend * adsBlend * (3f - 2f * adsBlend)
        val sprintFovBoost = when {
            isCurrentlySprinting && walkWeight > 0.35f && !allowAds -> 4.2f
            slideTimer > 0f && !allowAds -> 5.5f
            else -> 0f
        }
        cameraFov = Math3D.damp(cameraFov, Math3D.lerp(72f + sprintFovBoost, cfg.adsFov, adsEase), 12f, dt)

        weaponKickZ = Math3D.damp(weaponKickZ, 0f, 16f, dt)
        weaponKickRotX = Math3D.damp(weaponKickRotX, 0f, 14f, dt)

        val wantsTacSprint = isCurrentlySprinting &&
            walkWeight > 0.35f &&
            !firingHeld &&
            !allowAds &&
            !isReloading &&
            !isSwapping &&
            fireCooldown <= 0f
        sprintBlend = Math3D.damp(sprintBlend, if (wantsTacSprint) 1f else 0f, 10f, dt)

        updateViewModelState(dt)
    }

    private fun updateViewModelState(dt: Float) {
        if (dt > 0f) {
            lookSwayX = Math3D.damp(lookSwayX, 0f, 12f, dt)
            lookSwayY = Math3D.damp(lookSwayY, 0f, 12f, dt)
        }
        val settings = _settingsFlow.value
        val allowAds = (isAds || (settings.autoAdsOnFire && autoAdsHoldTimer > 0f)) && !isReloading && !isSwapping
        val cfg = GameConstants.WEAPONS.getValue(activeWeapon)
        if (activeSlot < 2 && isReloading && !isSwapping && activeWeapon != WeaponId.SHOTGUN) {
            playerReloading = true
            playerReloadProgress = Math3D.clamp(1f - reloadTimer / cfg.reloadTime, 0f, 1f)
        } else {
            playerReloading = false
            playerReloadProgress = 0f
        }

        viewModelState = ViewModelAnimator.compute(
            prev = viewModelState,
            activeSlot = activeSlot,
            activeWeapon = activeWeapon,
            selectedMelee = selectedMelee,
            walkWeight = walkWeight,
            walkBobTime = walkBobTime,
            sprintBlend = sprintBlend,
            adsBlend = adsBlend,
            idleBreathTime = idleBreathTime,
            landingDip = landingDip,
            lookSwayX = lookSwayX,
            lookSwayY = lookSwayY,
            isGrounded = isGrounded,
            playerVelY = playerVelY,
            weaponKickZ = weaponKickZ,
            weaponKickRotX = weaponKickRotX,
            slideTimer = slideTimer,
            allowAds = allowAds,
            isSwapping = isSwapping,
            swapTimer = swapTimer,
            swapDuration = swapDuration,
            isReloading = isReloading,
            reloadTimer = reloadTimer,
            shotgunReloadStage = shotgunReloadStage,
            shotgunStageTimer = shotgunStageTimer,
            shotgunStageDuration = shotgunStageDuration,
            meleeAttackTimer = meleeAttackTimer,
            meleeAttackDuration = meleeAttackDuration,
            meleeAttackHeavy = meleeAttackHeavy,
            isHealing = isHealing,
            healTimer = healTimer,
            tmpMagGrab = tmpMagGrab
        )
    }

    private fun triggerReloadInternal() {
        if (gamePhase != GamePhase.PLAYING || !playerAlive || activeSlot == 2 || activeSlot == 3 || isReloading || isSwapping) {
            return
        }
        val cfg = GameConstants.WEAPONS.getValue(activeWeapon)
        val ammo = ammoState.getValue(activeWeapon)
        if (ammo.mag >= cfg.magSize || ammo.reserve <= 0) return
        isReloading = true
        isAds = false
        sniperAimPendingFire = false
        if (activeWeapon == WeaponId.SHOTGUN) {
            shotgunInterruptToFire = false
            shotgunReloadStage = 1
            shotgunStageDuration = 0.22f
            shotgunStageTimer = 0.22f
            reloadTimer = 0.22f
        } else {
            reloadTimer = cfg.reloadTime
            sound.playReload(activeWeapon)
        }
    }

    private fun switchToSlotInternal(slot: Int, immediate: Boolean) {
        if (selectedMode == GameMode.KNIVES && (slot == 0 || slot == 1)) return
        if (slot == 3 && medkitCount <= 0) return
        if (!immediate && slot == activeSlot && !isSwapping) return
        if (!immediate && isSwapping && slot == swapTargetSlot) return

        if (isReloading) {
            isReloading = false
            reloadTimer = 0f
            shotgunReloadStage = 0
            shotgunStageTimer = 0f
            shotgunInterruptToFire = false
        }
        if (isHealing) {
            isHealing = false
            healTimer = 0f
        }
        isAds = false
        autoAdsHoldTimer = 0f
        sniperAimPendingFire = false
        fireJustPressed = false
        fireJustReleased = false
        meleeAttackTimer = 0f
        meleeHitEvaluated = false

        if (slot != 3) prevSlotBeforeMedkit = slot

        if (immediate) {
            isSwapping = false
            swapTimer = 0f
            swapSwitched = true
            activeSlot = slot
            if (slot == 0 || slot == 1) {
                activeWeapon = if (slot == 0) loadoutWeapons.first else loadoutWeapons.second
            }
            fireCooldown = 0.15f
            return
        }

        isSwapping = true
        swapTimer = swapDuration
        swapTargetSlot = slot
        swapSwitched = false
        fireCooldown = 0.25f
    }

    private fun triggerMeleeAttackInternal(heavy: Boolean) {
        if (gamePhase != GamePhase.PLAYING || !playerAlive || activeSlot != 2 || isSwapping || fireCooldown > 0f || meleeAttackTimer > 0f) {
            return
        }
        val cfg = GameConstants.MELEES.getValue(selectedMelee)
        meleeAttackHeavy = heavy
        meleeAttackDuration = when (selectedMelee) {
            MeleeId.KNIFE -> if (heavy) 0.4f else 0.26f
            MeleeId.WRENCH -> if (heavy) 0.48f else 0.33f
            MeleeId.KATANA -> if (heavy) 0.46f else 0.3f
        }
        meleeAttackTimer = meleeAttackDuration
        fireCooldown = if (heavy) cfg.heavyCooldown else cfg.cooldown
        meleeHitEvaluated = false
        sound.playMeleeSwing(selectedMelee, heavy)
    }

    private fun evaluateMeleeHit() {
        val map = currentMap ?: return
        val cfg = GameConstants.MELEES.getValue(selectedMelee)
        Math3D.rotateYXZ(0f, 0f, -1f, cameraPitch, cameraYaw, cameraRoll, tmpRayDir)
        tmpRayDir.normalize()

        val isTeamMode = selectedMode == GameMode.TDM || selectedMode == GameMode.KNIVES
        val playerTeam = if (isTeamMode) Team.BLUE else Team.FFA

        val rawMapDist = Math3D.raycastWorld(
            cameraPos.x, cameraPos.y, cameraPos.z,
            tmpRayDir.x, tmpRayDir.y, tmpRayDir.z,
            0.05f, cfg.reach, map.colliders, tmpMapNormal
        )
        val hitMap = rawMapDist in 0.05f..cfg.reach
        val mapDist = if (hitMap) rawMapDist else cfg.reach

        val botHit = botManager.raycastBots(
            cameraPos.x, cameraPos.y, cameraPos.z,
            tmpRayDir.x, tmpRayDir.y, tmpRayDir.z,
            0.05f, mapDist, playerTeam, isTeamMode
        )

        if (botHit != null) {
            val bot = botHit.bot
            val headshot = botHit.isHeadshot
            val baseDmg = if (meleeAttackHeavy) cfg.heavyDamage else cfg.damage
            val dmg = (baseDmg * (if (headshot) cfg.headshotMultiplier else 1f)).roundToInt().toFloat()
            vfx.spawnImpact(botHit.point, botHit.normal, true)
            val killed = botManager.damageBot(bot, dmg, playerPos, BotDeathStyle.NORMAL, "player")
            sound.playMeleeHit(selectedMelee, if (headshot) "head" else "flesh")
            sound.playHitmarker(headshot, killed)
            emitHitmarker(headshot, killed)
            cameraShake = if (meleeAttackHeavy) 0.022f else 0.012f

            if (killed) {
                playerKills++
                sound.playDeathGroan(bot.position.distanceTo(cameraPos))
                if (isTeamMode) blueScore++ else blueScore = max(blueScore, playerKills)
                pushKillFeed(playerName, playerTeam, bot.name, bot.team, cfg.name, headshot)
                emitBanner(
                    if (headshot) "${cfg.name} HEADSHOT!" else "${cfg.name} KILL",
                    if (headshot) 160 else 125,
                    headshot
                )
                checkScoreVictory()
            }
            return
        }

        if (hitMap) {
            val pt = Vec3(
                cameraPos.x + tmpRayDir.x * mapDist,
                cameraPos.y + tmpRayDir.y * mapDist,
                cameraPos.z + tmpRayDir.z * mapDist
            )
            vfx.spawnImpact(pt, tmpMapNormal, false)
            sound.playMeleeHit(selectedMelee, "wall")
            cameraShake = 0.006f
        }
    }

    private fun firePlayerWeapon(effectiveAds: Boolean) {
        val map = currentMap ?: return
        val cfg = GameConstants.WEAPONS.getValue(activeWeapon)
        val ammo = ammoState.getValue(activeWeapon)
        val mount = WeaponMounts.WEAPON_MOUNTS.getValue(activeWeapon)

        ammo.mag = max(0, ammo.mag - 1)
        playerShotSeq++
        fireCooldown = 60f / cfg.rpm

        recoilPitch += cfg.recoilPitch * (if (effectiveAds) 0.65f else 1.0f)
        recoilYaw += (Random.nextFloat() - 0.5f) * cfg.recoilYaw
        val isMythic = activeWeapon == WeaponId.AK47_MYTHIC
        val heavyKick = activeWeapon == WeaponId.AWP || activeWeapon == WeaponId.SHOTGUN
        val medKick = activeWeapon == WeaponId.DEAGLE || activeWeapon == WeaponId.AK47 || activeWeapon == WeaponId.AKS_TACTICAL || isMythic
        weaponKickZ = if (heavyKick) 0.11f else if (medKick) 0.072f else 0.044f
        weaponKickRotX = if (heavyKick) 0.18f else if (medKick) 0.12f else 0.062f
        cameraShake = if (heavyKick) 0.025f else if (medKick) 0.015f else 0.0075f

        sound.playShot(activeWeapon, 1.0f)

        val vm = viewModelState
        Math3D.rotateYXZ(
            vm.posX + mount.muzzleLocal.x,
            vm.posY + mount.muzzleLocal.y,
            vm.posZ + mount.muzzleLocal.z,
            cameraPitch, cameraYaw, cameraRoll, tmpMuzzlePos
        )
        tmpMuzzlePos.x += cameraPos.x
        tmpMuzzlePos.y += cameraPos.y
        tmpMuzzlePos.z += cameraPos.z

        if (!cfg.isSniperScope || adsBlend < 0.78f) {
            Math3D.rotateYXZ(0f, 0f, -1f, cameraPitch, cameraYaw, cameraRoll, tmpForward)
            vfx.spawnMuzzleFlash(tmpMuzzlePos, tmpForward, isMythic, activeWeapon)
            muzzleLightPos.copyFrom(tmpMuzzlePos)
            muzzleLightIntensity = 1.0f
            muzzleLightMythic = isMythic
        }

        Math3D.rotateYXZ(
            vm.posX + mount.ejectLocal.x,
            vm.posY + mount.ejectLocal.y,
            vm.posZ + mount.ejectLocal.z,
            cameraPitch, cameraYaw, cameraRoll, tmpEjectPos
        )
        tmpEjectPos.x += cameraPos.x
        tmpEjectPos.y += cameraPos.y
        tmpEjectPos.z += cameraPos.z
        Math3D.rotateYXZ(1f, 0f, 0f, cameraPitch, cameraYaw, cameraRoll, tmpRight)
        Math3D.rotateYXZ(0f, 1f, 0f, cameraPitch, cameraYaw, cameraRoll, tmpUp)
        vfx.spawnShellCasing(tmpEjectPos, tmpRight, tmpUp, activeWeapon)

        val spread = if (effectiveAds) cfg.adsSpread else cfg.hipSpread
        val pellets = cfg.pellets
        val isTeamMode = selectedMode == GameMode.TDM || selectedMode == GameMode.KNIVES
        val playerTeam = if (isTeamMode) Team.BLUE else Team.FFA

        data class DmgAccum(var dmg: Float, var headshot: Boolean)
        val botDmgTotals = mutableMapOf<BotAgent, DmgAccum>()

        for (p in 0 until pellets) {
            val sx = (Random.nextFloat() - 0.5f) * spread
            val sy = (Random.nextFloat() - 0.5f) * spread
            Math3D.rotateYXZ(sx, sy, -1f, cameraPitch, cameraYaw, cameraRoll, tmpRayDir)
            tmpRayDir.normalize()

            val rawMapDist = Math3D.raycastWorld(
                cameraPos.x, cameraPos.y, cameraPos.z,
                tmpRayDir.x, tmpRayDir.y, tmpRayDir.z,
                0.1f, cfg.range, map.colliders, tmpMapNormal
            )
            val hitMap = rawMapDist in 0.1f..cfg.range
            val mapDist = if (hitMap) rawMapDist else cfg.range

            val botHit = botManager.raycastBots(
                cameraPos.x, cameraPos.y, cameraPos.z,
                tmpRayDir.x, tmpRayDir.y, tmpRayDir.z,
                0.1f, mapDist, playerTeam, isTeamMode
            )

            val tracerStyle = if (isMythic) TracerStyle.MYTHIC else TracerStyle.PLAYER
            if (botHit != null) {
                vfx.spawnTracer(tmpMuzzlePos, botHit.point, tracerStyle, activeWeapon)
                vfx.spawnImpact(botHit.point, botHit.normal, true, isMythic, activeWeapon, botHit.isHeadshot)
                val dmg = (cfg.damage * (if (botHit.isHeadshot) cfg.headshotMultiplier else 1f)).roundToInt().toFloat()
                val prev = botDmgTotals[botHit.bot]
                if (prev == null) {
                    botDmgTotals[botHit.bot] = DmgAccum(dmg, botHit.isHeadshot)
                } else {
                    prev.dmg += dmg
                    prev.headshot = prev.headshot || botHit.isHeadshot
                }
            } else if (hitMap) {
                val hitPt = Vec3(
                    cameraPos.x + tmpRayDir.x * mapDist,
                    cameraPos.y + tmpRayDir.y * mapDist,
                    cameraPos.z + tmpRayDir.z * mapDist
                )
                vfx.spawnTracer(tmpMuzzlePos, hitPt, tracerStyle, activeWeapon)
                vfx.spawnImpact(hitPt, tmpMapNormal, false, isMythic, activeWeapon)
            } else {
                val farEnd = Vec3(
                    cameraPos.x + tmpRayDir.x * 60f,
                    cameraPos.y + tmpRayDir.y * 60f,
                    cameraPos.z + tmpRayDir.z * 60f
                )
                vfx.spawnTracer(tmpMuzzlePos, farEnd, tracerStyle, activeWeapon)
            }
        }

        if (botDmgTotals.isNotEmpty()) {
            var anyHeadshot = false
            var anyKilled = false
            for ((bot, info) in botDmgTotals) {
                if (!bot.alive) continue
                val killed = botManager.damageBot(
                    bot, info.dmg, playerPos,
                    if (isMythic) BotDeathStyle.DIAMOND else BotDeathStyle.NORMAL, "player"
                )
                if (info.headshot) anyHeadshot = true
                if (killed) {
                    anyKilled = true
                    playerKills++
                    if (isMythic) {
                        vfx.spawnCrystalFreezeBurst(bot.position)
                        sound.playCrystalFreeze()
                    } else {
                        sound.playDeathGroan(bot.position.distanceTo(cameraPos))
                    }
                    if (isTeamMode) blueScore++ else blueScore = max(blueScore, playerKills)
                    pushKillFeed(playerName, playerTeam, bot.name, bot.team, cfg.name, info.headshot)
                    emitBanner(
                        when {
                            isMythic && info.headshot -> "MYTHIC HEADSHOT SHATTER!"
                            isMythic -> "CRYSTAL SHATTER KILL!"
                            info.headshot -> "HEADSHOT KILL!"
                            else -> "ELIMINATED ${bot.name}"
                        },
                        if (info.headshot) 150 else 100,
                        info.headshot
                    )
                }
            }
            sound.playBulletBodyImpact(anyHeadshot)
            sound.playHitmarker(anyHeadshot, anyKilled)
            emitHitmarker(anyHeadshot, anyKilled)
            if (anyKilled) checkScoreVictory()
        }
    }

    private fun pickupLootInternal(item: GroundLootItem) {
        when (item.kind) {
            LootKind.MEDKIT -> {
                if (medkitCount >= GameConstants.MAX_MEDKITS) {
                    emitBanner("MEDKIT CAPACITY FULL (${GameConstants.MAX_MEDKITS}/${GameConstants.MAX_MEDKITS})", 0, false)
                    return
                }
                medkitCount++
                sound.playLootPickup()
                supplyDrops.removeLootItem(item)
                emitBanner("PICKED UP MEDKIT [+1]", 0, true)
            }
            LootKind.AMMO -> {
                val wId = item.weaponId
                if (selectedMode == GameMode.KNIVES || wId == null) return
                val amt = item.ammoAmount ?: 30
                ammoState.getValue(wId).reserve += amt
                sound.playLootPickup()
                supplyDrops.removeLootItem(item)
                emitBanner("AMMO PICKUP: ${GameConstants.WEAPONS.getValue(wId).name} (+$amt)", 0, false)
            }
            LootKind.WEAPON -> {
                val wId = item.weaponId
                if (selectedMode == GameMode.KNIVES || wId == null) return
                val cfg = GameConstants.WEAPONS.getValue(wId)
                if (loadoutWeapons.first == wId) {
                    ammoState.getValue(wId).reserve += cfg.magSize * 2
                    switchToSlotInternal(0, true)
                } else if (loadoutWeapons.second == wId) {
                    ammoState.getValue(wId).reserve += cfg.magSize * 2
                    switchToSlotInternal(1, true)
                } else {
                    val targetSlot = if (activeSlot == 1) 1 else 0
                    loadoutWeapons = if (targetSlot == 0) wId to loadoutWeapons.second else loadoutWeapons.first to wId
                    val st = ammoState.getValue(wId)
                    st.mag = cfg.magSize
                    st.reserve = max(st.reserve, cfg.magSize * 3)
                    switchToSlotInternal(targetSlot, true)
                    publishLobbyUi()
                }
                sound.playLootPickup()
                supplyDrops.removeLootItem(item)
                emitBanner("EQUIPPED ${cfg.name}", 0, true)
            }
        }
    }

    private fun applyPlayerDamage(amount: Float, attacker: BotAgent, headshot: Boolean) {
        if (!playerAlive || gamePhase != GamePhase.PLAYING) return
        playerHealth = max(0f, playerHealth - amount)
        cameraShake = if (headshot) 0.032f else 0.022f
        sound.playHurt()
        _damageFlashFlow.value = _damageFlashFlow.value + 1

        if (playerHealth <= 0f) {
            playerAlive = false
            playerDeaths++
            playerRespawnTimer = 3.0f
            deathElapsed = 0f
            deathStartEye = currentEyeHeight
            deathRollDir = if (Random.nextFloat() < 0.5f) 1 else -1
            isAds = false
            autoAdsHoldTimer = 0f
            isReloading = false
            shotgunReloadStage = 0
            shotgunInterruptToFire = false
            isHealing = false
            healTimer = 0f
            firingHeld = false
            fireJustPressed = false
            fireJustReleased = false
            sniperAimPendingFire = false
            sound.playDeathGroan(0f)
            attacker.kills++

            val isTeamMode = selectedMode == GameMode.TDM || selectedMode == GameMode.KNIVES
            if (isTeamMode) redScore++
            val attackerWeaponName = if (attacker.holdingMelee) {
                GameConstants.MELEES.getValue(attacker.meleeId).name
            } else {
                GameConstants.WEAPONS.getValue(attacker.weapon).name
            }
            pushKillFeed(
                attacker.name, attacker.team,
                playerName, if (isTeamMode) Team.BLUE else Team.FFA,
                attackerWeaponName, headshot
            )
            checkScoreVictory()
        }
    }

    private fun handleBotKilledBot(killer: BotAgent, victim: BotAgent, headshot: Boolean) {
        val isTeamMode = selectedMode == GameMode.TDM || selectedMode == GameMode.KNIVES
        if (isTeamMode) {
            if (killer.team == Team.BLUE) blueScore++ else if (killer.team == Team.RED) redScore++
        } else {
            redScore = max(redScore, killer.kills)
        }
        val weaponName = if (killer.holdingMelee) {
            GameConstants.MELEES.getValue(killer.meleeId).name
        } else {
            GameConstants.WEAPONS.getValue(killer.weapon).name
        }
        pushKillFeed(killer.name, killer.team, victim.name, victim.team, weaponName, headshot)
        checkScoreVictory()
    }

    private fun pushKillFeed(
        killerName: String,
        killerTeam: Team,
        victimName: String,
        victimTeam: Team,
        weaponName: String,
        headshot: Boolean
    ) {
        killFeed.add(
            KillFeedEntry(
                id = killFeedSeq++,
                killerName = killerName,
                killerTeam = killerTeam,
                victimName = victimName,
                victimTeam = victimTeam,
                weaponName = weaponName,
                headshot = headshot,
                timestampMs = System.currentTimeMillis()
            )
        )
        if (killFeed.size > 5) killFeed.removeAt(0)
    }

    private fun checkScoreVictory() {
        val target = GameConstants.GAME_MODES.getValue(selectedMode).targetScore
        val isTeamMode = selectedMode == GameMode.TDM || selectedMode == GameMode.KNIVES
        if (isTeamMode) {
            if (blueScore >= target || redScore >= target) finishMatchInternal()
        } else {
            var topBotKills = 0
            for (b in botManager.bots) {
                if (b.kills > topBotKills) topBotKills = b.kills
            }
            if (playerKills >= target || topBotKills >= target) finishMatchInternal()
        }
    }

    private fun finishMatchInternal() {
        if (gamePhase == GamePhase.GAMEOVER) return
        gamePhase = GamePhase.GAMEOVER
        isAds = false
        autoAdsHoldTimer = 0f
        isHealing = false
        firingHeld = false
        fireJustPressed = false
        fireJustReleased = false
        sniperAimPendingFire = false
        touchMoveX = 0f
        touchMoveY = 0f
        _scoreboardFlow.value = false

        val isTeamMode = selectedMode == GameMode.TDM || selectedMode == GameMode.KNIVES
        val victory = if (isTeamMode) {
            blueScore >= redScore
        } else {
            var topBot = 0
            for (b in botManager.bots) {
                if (b.kills > topBot) topBot = b.kills
            }
            playerKills >= topBot
        }

        sound.playMatchEnd(victory)
        val snap = buildSnapshot()
        _hudFlow.value = snap
        _phaseFlow.value = GamePhase.GAMEOVER
        _victoryFlow.value = VictoryUiState(victory, snap)
    }

    private fun buildSnapshot(): HudSnapshot {
        val cfg = GameConstants.WEAPONS.getValue(activeWeapon)
        val ammo = ammoState.getValue(activeWeapon)
        val modeCfg = GameConstants.GAME_MODES.getValue(selectedMode)
        val isTeamMode = selectedMode == GameMode.TDM || selectedMode == GameMode.KNIVES

        val scoreboard = mutableListOf(
            ScoreboardEntry(
                id = "player",
                name = playerName,
                team = if (isTeamMode) Team.BLUE else Team.FFA,
                kills = playerKills,
                deaths = playerDeaths,
                isPlayer = true
            )
        )
        for (b in botManager.bots) {
            scoreboard.add(
                ScoreboardEntry(
                    id = b.id,
                    name = b.name,
                    team = b.team,
                    kills = b.kills,
                    deaths = b.deaths,
                    isPlayer = false
                )
            )
        }
        scoreboard.sortWith(compareByDescending<ScoreboardEntry> { it.kills }.thenBy { it.deaths })

        var topFfaBot = 0
        for (b in botManager.bots) {
            if (b.kills > topFfaBot) topFfaBot = b.kills
        }

        var nearbyPrompt: String? = null
        var nearbyKind: String? = null
        val c = nearbyCrate
        val l = nearbyLoot
        if (c != null) {
            nearbyPrompt = "OPEN SUPPLY CRATE"
            nearbyKind = "crate"
        } else if (l != null) {
            nearbyPrompt = "PICK UP • ${l.labelFa}"
            nearbyKind = l.kind.name.lowercase()
        }

        val settings = _settingsFlow.value
        val effectiveAds = isAds || (settings.autoAdsOnFire && autoAdsHoldTimer > 0f)
        val spreadPx = when (activeSlot) {
            2 -> if (meleeAttackTimer > 0f) 20f else 8f
            3 -> 6f
            else -> if (effectiveAds) 4f else if (firingHeld) 24f else 12f
        }

        val reloadProg = if (!isReloading) 0f else if (activeWeapon == WeaponId.SHOTGUN) {
            Math3D.clamp(ammo.mag.toFloat() / max(1, cfg.magSize), 0.05f, 1f)
        } else {
            Math3D.clamp(1f - reloadTimer / cfg.reloadTime, 0f, 1f)
        }

        val radarEntities = ArrayList<RadarEntity>(botManager.bots.size)
        for (b in botManager.bots) {
            if (!b.alive) continue
            radarEntities.add(
                RadarEntity(
                    x = b.position.x,
                    z = b.position.z,
                    yaw = b.yaw,
                    team = b.team,
                    isFriendly = isTeamMode && b.team == Team.BLUE
                )
            )
        }

        return HudSnapshot(
            health = playerHealth,
            maxHealth = playerMaxHealth,
            ammoInMag = ammo.mag,
            ammoReserve = ammo.reserve,
            isReloading = isReloading,
            reloadProgress = reloadProg,
            isSwapping = isSwapping,
            activeSlot = activeSlot,
            activeWeapon = activeWeapon,
            activeMelee = selectedMelee,
            isMeleeEquipped = activeSlot == 2,
            isMedkitEquipped = activeSlot == 3,
            medkitCount = medkitCount,
            maxMedkits = GameConstants.MAX_MEDKITS,
            isHealing = isHealing,
            healProgress = if (isHealing) Math3D.clamp(1f - healTimer / GameConstants.MEDKIT_USE_DURATION, 0f, 1f) else 0f,
            meleeReachMeters = GameConstants.MELEES.getValue(selectedMelee).reach,
            loadoutWeapons = loadoutWeapons,
            isAds = effectiveAds,
            adsBlend = adsBlend,
            isSniperReleaseFire = activeSlot < 2 && cfg.isSniperScope && settings.autoAdsOnFire,
            isSliding = slideTimer > 0f,
            stamina = playerStamina,
            currentFps = currentFps,
            blueScore = if (isTeamMode) blueScore else playerKills,
            redScore = if (isTeamMode) redScore else topFfaBot,
            targetScore = modeCfg.targetScore,
            timeRemaining = timeRemaining,
            gameMode = selectedMode,
            playerKills = playerKills,
            playerDeaths = playerDeaths,
            playerName = playerName,
            isDead = !playerAlive,
            respawnTimer = max(0f, playerRespawnTimer),
            crosshairSpread = spreadPx,
            nearbyInteractPrompt = nearbyPrompt,
            nearbyInteractKind = nearbyKind,
            playerX = playerPos.x,
            playerZ = playerPos.z,
            playerYaw = yaw,
            radarEntities = radarEntities,
            supplyDropsOnRadar = supplyDrops.getRadarMarkers(),
            killFeed = killFeed.toList(),
            scoreboard = scoreboard
        )
    }

    private fun emitHud() {
        _hudFlow.value = buildSnapshot()
    }

    fun release() {
        sound.release()
    }
}
