package com.example.strikezone.engine

import com.example.strikezone.model.BotDifficulty
import com.example.strikezone.model.MeleeId
import com.example.strikezone.model.Team
import com.example.strikezone.model.WeaponId

enum class BotAiRole {
    CAMPER,
    DEFENDER,
    FLANKER,
    RUSHER
}

enum class BotDeathStyle {
    NORMAL,
    DIAMOND
}

class BotAgent(
    val id: String,
    val name: String,
    val team: Team,
    val aiRole: BotAiRole,
    val position: Vec3,
    val prevPosition: Vec3,
    val velocity: Vec3 = Vec3(),
    var yaw: Float = 0f,
    var health: Float = 100f,
    val maxHealth: Float = 100f,
    var alive: Boolean = true,
    var respawnTimer: Float = 0f,
    var kills: Int = 0,
    var deaths: Int = 0,
    var weapon: WeaponId,
    val meleeId: MeleeId,
    var holdingMelee: Boolean = false,
    var meleeSwingTimer: Float = 0f,
    var ammoInMag: Int = 30,
    var reloadTimer: Float = 0f,
    var targetWaypoint: Vec3,
    var camperSpotTimer: Float = 0f,
    var campLookYaw: Float = 0f,
    var campSecondaryYaw: Float = 0f,
    var campSweepPhase: Float = 0f,
    var campKillsHere: Int = 0,
    var strafeDir: Int = 1,
    var strafeTimer: Float = 1f,
    var fireCooldown: Float = 0.4f,
    var burstRemaining: Int = 4,
    var burstPauseTimer: Float = 0f,
    var flashTimer: Float = 0f,
    var walkPhase: Float = 0f,
    var walkWeight: Float = 0f,
    var reactionTimer: Float = 0.3f,
    var takingCoverTimer: Float = 0f,
    var alertTimer: Float = 0f,
    var lastKnownEnemyPos: Vec3? = null,
    var personalAmbushPos: Vec3? = null,
    var personalAmbushHits: Int = 0,
    var personalAmbushTime: Float = -100f,
    var preAimPos: Vec3? = null,
    var counterFlankTarget: Vec3? = null,
    var counterFlankTimer: Float = 0f,
    var crouchAmount: Float = 0f,
    var crouchTimer: Float = 0f,
    var slideTimer: Float = 0f,
    var slideCooldown: Float = 0f,
    val slideDir: Vec3 = Vec3(0f, 0f, 1f),
    var stuckTimer: Float = 0f,
    val lastCheckPos: Vec3,
    var deathElapsed: Float = 0f,
    var deathDir: Int = 1,
    var deathSideRoll: Float = 0f,
    var deathStyle: BotDeathStyle = BotDeathStyle.NORMAL,
    var crystalStage: Int = 0,
    var badgeVisible: Boolean = true,
    var badgeRevision: Int = 1
)

data class BotHitTestResult(
    val bot: BotAgent,
    val distance: Float,
    val isHeadshot: Boolean,
    val point: Vec3,
    val normal: Vec3
)

data class CampAnchor(
    val pos: Vec3,
    val primaryYaw: Float,
    val secondaryYaw: Float,
    val sightScore: Float,
    val avgSightRange: Float,
    val hasNearbyCover: Boolean,
    val isElevated: Boolean
)

class ThreatZone(
    val attackerPos: Vec3,
    val victimPos: Vec3,
    val threatenedTeam: Team,
    val attackerId: String,
    var dangerCount: Int,
    var lastSeenTime: Float
)

internal fun diffRank(d: BotDifficulty): Int = when (d) {
    BotDifficulty.EASY -> 0
    BotDifficulty.NORMAL -> 1
    BotDifficulty.HARD -> 2
    BotDifficulty.VETERAN -> 3
}
