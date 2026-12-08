package com.example.strikezone.model

enum class WeaponId(val id: String) {
    M4A1("m4a1"),
    AK47("ak47"),
    AK47_MYTHIC("ak47_mythic"),
    AKS_TACTICAL("aks_tactical"),
    MP5("mp5"),
    P90("p90"),
    SHOTGUN("shotgun"),
    AWP("awp"),
    DEAGLE("deagle");

    companion object {
        fun fromId(raw: String?): WeaponId? = entries.firstOrNull { it.id == raw }
    }
}

enum class MeleeId(val id: String) {
    KNIFE("knife"),
    WRENCH("wrench"),
    KATANA("katana");

    companion object {
        fun fromId(raw: String?): MeleeId? = entries.firstOrNull { it.id == raw }
    }
}

enum class SkinId(val id: String) {
    MATTE_BLACK("matte_black"),
    GOLD("gold"),
    RED_TIGER("red_tiger"),
    CYBER_NEON("cyber_neon");

    companion object {
        fun fromId(raw: String?): SkinId? = entries.firstOrNull { it.id == raw }
    }
}

enum class MapId(val id: String) {
    NUKETOWN("nuketown"),
    CARGO("cargo"),
    KILLHOUSE("killhouse"),
    BAZAAR("bazaar");

    companion object {
        fun fromId(raw: String?): MapId? = entries.firstOrNull { it.id == raw }
    }
}

enum class GameMode(val id: String) {
    TDM("tdm"),
    DEATHMATCH("deathmatch"),
    KNIVES("knives");

    companion object {
        fun fromId(raw: String?): GameMode? = entries.firstOrNull { it.id == raw }
    }
}

enum class Team {
    BLUE,
    RED,
    FFA
}

enum class GamePhase {
    LOBBY,
    PLAYING,
    PAUSED,
    GAMEOVER
}

enum class GraphicsQuality(val id: String) {
    LOW("low"),
    MEDIUM("medium"),
    HIGH("high"),
    ULTRA("ultra");

    companion object {
        fun fromId(raw: String?): GraphicsQuality? = entries.firstOrNull { it.id == raw }
    }
}

enum class BotDifficulty(val id: String) {
    EASY("easy"),
    NORMAL("normal"),
    HARD("hard"),
    VETERAN("veteran");

    companion object {
        fun fromId(raw: String?): BotDifficulty? = entries.firstOrNull { it.id == raw }
    }
}

enum class HudControlId(val id: String) {
    STICK("stick"),
    FIRE("fire"),
    ADS("ads"),
    JUMP("jump"),
    CROUCH("crouch"),
    RELOAD("reload"),
    HEAL("heal"),
    INTERACT("interact"),
    SLOTS("slots")
}

enum class LootKind {
    WEAPON,
    AMMO,
    MEDKIT
}

enum class SupplyDropState {
    FALLING,
    LANDED,
    OPENED
}

data class WeaponStats(
    val damage: Int,
    val fireRate: Int,
    val accuracy: Int,
    val mobility: Int
)

data class WeaponConfig(
    val id: WeaponId,
    val name: String,
    val categoryFa: String,
    val descriptionFa: String,
    val isMythic: Boolean = false,
    val slot: Int,
    val damage: Float,
    val headshotMultiplier: Float,
    val rpm: Float,
    val automatic: Boolean,
    val pellets: Int,
    val magSize: Int,
    val reserveAmmo: Int,
    val reloadTime: Float,
    val adsFov: Float,
    val adsSpeed: Float,
    val moveSpeedMult: Float,
    val hipSpread: Float,
    val adsSpread: Float,
    val recoilPitch: Float,
    val recoilYaw: Float,
    val range: Float,
    val isSniperScope: Boolean,
    val stats: WeaponStats
)

data class MeleeStats(
    val damage: Int,
    val speed: Int,
    val reach: Int,
    val mobility: Int
)

data class MeleeConfig(
    val id: MeleeId,
    val name: String,
    val nameFa: String,
    val categoryFa: String,
    val descriptionFa: String,
    val damage: Float,
    val heavyDamage: Float,
    val headshotMultiplier: Float,
    val cooldown: Float,
    val heavyCooldown: Float,
    val reach: Float,
    val moveSpeedMult: Float,
    val stats: MeleeStats
)

data class SkinConfig(
    val id: SkinId,
    val nameFa: String,
    val nameEn: String,
    val swatchColor: Long,
    val accentColor: Long
)

data class MapConfig(
    val id: MapId,
    val nameEn: String,
    val nameFa: String,
    val subtitleFa: String,
    val skyTop: Int,
    val skyBottom: Int,
    val fogColor: Int,
    val fogDensity: Float,
    val ambientSky: Int,
    val ambientGround: Int,
    val sunColor: Int,
    val sunIntensity: Float,
    val sunPosition: Triple<Float, Float, Float>
)

data class BotDifficultyConfig(
    val id: BotDifficulty,
    val nameFa: String,
    val nameEn: String,
    val descFa: String,
    val reactionTime: Float,
    val aimSpreadMult: Float,
    val hitAccuracyMult: Float,
    val turnSpeed: Float,
    val moveSpeedMult: Float,
    val evadeChance: Float,
    val slideChance: Float,
    val crouchPeekChance: Float,
    val leadTarget: Float,
    val burstMax: Int,
    val memoryDuration: Float,
    val visionRange: Float
)

data class GameModeConfig(
    val id: GameMode,
    val nameFa: String,
    val nameEn: String,
    val targetScore: Int,
    val descFa: String
)

data class WorldBounds(
    val minX: Float,
    val maxX: Float,
    val minZ: Float,
    val maxZ: Float
)

data class ColliderBox(
    val minX: Float,
    val maxX: Float,
    val minY: Float,
    val maxY: Float,
    val minZ: Float,
    val maxZ: Float,
    val isRamp: Boolean = false,
    val rampAxis: Char = 'z',
    val rampSlope: Float = 1f,
    val hollowUnder: Boolean = false,
    val isCylinder: Boolean = false,
    val cx: Float = 0f,
    val cz: Float = 0f,
    val radius: Float = 0f,
    val rotY: Float = 0f,
    val halfW: Float = 0f,
    val halfD: Float = 0f,
    val cosY: Float = 1f,
    val sinY: Float = 0f,
    val blocksMovement: Boolean = true,
    val blocksBullets: Boolean = true
)

data class GameSettings(
    val graphicsQuality: GraphicsQuality = GraphicsQuality.MEDIUM,
    val targetFps: Int = 60,
    val sensitivity: Float = 1.0f,
    val botDifficulty: BotDifficulty = BotDifficulty.NORMAL,
    val autoAdsOnFire: Boolean = false
)

data class HudControlPlacement(
    val xPct: Float,
    val yPct: Float,
    val scale: Float = 1f
)

typealias HudLayoutConfig = Map<HudControlId, HudControlPlacement>

data class KillFeedEntry(
    val id: Int,
    val killerName: String,
    val killerTeam: Team,
    val victimName: String,
    val victimTeam: Team,
    val weaponName: String,
    val headshot: Boolean,
    val timestampMs: Long
)

data class ScoreboardEntry(
    val id: String,
    val name: String,
    val team: Team,
    val kills: Int,
    val deaths: Int,
    val isPlayer: Boolean
)

data class RadarEntity(
    val x: Float,
    val z: Float,
    val yaw: Float,
    val team: Team,
    val isFriendly: Boolean
)

data class SupplyDropRadarMarker(
    val x: Float,
    val z: Float,
    val state: SupplyDropState
)

data class HudSnapshot(
    val health: Float = 100f,
    val maxHealth: Float = 100f,
    val ammoInMag: Int = 30,
    val ammoReserve: Int = 150,
    val isReloading: Boolean = false,
    val reloadProgress: Float = 0f,
    val isSwapping: Boolean = false,
    val activeSlot: Int = 0,
    val activeWeapon: WeaponId = WeaponId.M4A1,
    val activeMelee: MeleeId = MeleeId.KNIFE,
    val isMeleeEquipped: Boolean = false,
    val isMedkitEquipped: Boolean = false,
    val medkitCount: Int = 1,
    val maxMedkits: Int = 3,
    val isHealing: Boolean = false,
    val healProgress: Float = 0f,
    val meleeReachMeters: Float = 1.65f,
    val loadoutWeapons: Pair<WeaponId, WeaponId> = WeaponId.M4A1 to WeaponId.DEAGLE,
    val isAds: Boolean = false,
    val adsBlend: Float = 0f,
    val isSniperReleaseFire: Boolean = false,
    val isSliding: Boolean = false,
    val stamina: Float = 100f,
    val currentFps: Int = 60,
    val blueScore: Int = 0,
    val redScore: Int = 0,
    val targetScore: Int = 30,
    val timeRemaining: Float = 480f,
    val gameMode: GameMode = GameMode.TDM,
    val playerKills: Int = 0,
    val playerDeaths: Int = 0,
    val playerName: String = "PLAYER-1",
    val isDead: Boolean = false,
    val respawnTimer: Float = 0f,
    val crosshairSpread: Float = 0f,
    val nearbyInteractPrompt: String? = null,
    val nearbyInteractKind: String? = null,
    val playerX: Float = 0f,
    val playerZ: Float = 0f,
    val playerYaw: Float = 0f,
    val radarEntities: List<RadarEntity> = emptyList(),
    val supplyDropsOnRadar: List<SupplyDropRadarMarker> = emptyList(),
    val killFeed: List<KillFeedEntry> = emptyList(),
    val scoreboard: List<ScoreboardEntry> = emptyList()
)

data class UiBannerEvent(
    val id: Int,
    val text: String,
    val points: Int,
    val highlight: Boolean
)

data class HitmarkerEvent(
    val id: Int,
    val headshot: Boolean,
    val killed: Boolean
)

data class LobbyUiState(
    val selectedWeapon: WeaponId = WeaponId.M4A1,
    val loadoutWeapons: Pair<WeaponId, WeaponId> = WeaponId.M4A1 to WeaponId.DEAGLE,
    val editingLoadoutSlot: Int = 0,
    val selectedMelee: MeleeId = MeleeId.KNIFE,
    val selectedSkin: SkinId = SkinId.MATTE_BLACK,
    val selectedMap: MapId = MapId.NUKETOWN,
    val selectedMode: GameMode = GameMode.TDM,
    val lobbyViewMode: String = "main",
    val lobbyShowcaseMode: String = "weapon"
)

data class VictoryState(
    val winnerLabel: String,
    val playerWon: Boolean,
    val blueScore: Int,
    val redScore: Int,
    val playerKills: Int,
    val playerDeaths: Int,
    val scoreboard: List<ScoreboardEntry>,
    val gameMode: GameMode
)
