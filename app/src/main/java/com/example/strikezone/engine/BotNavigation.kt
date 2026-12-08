package com.example.strikezone.engine

import com.example.strikezone.model.BotDifficulty
import com.example.strikezone.model.ColliderBox
import com.example.strikezone.model.Team
import com.example.strikezone.model.WeaponId
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.sin
import kotlin.random.Random

internal class BotTacticsHelper {
    private val probeFrom = Vec3()
    private val probeTo = Vec3()
    private val piF = PI.toFloat()
    private val twoPiF = (2.0 * PI).toFloat()

    fun angleDiff(a: Float, b: Float): Float {
        var diff = (b - a + piF) % twoPiF
        if (diff < 0f) diff += twoPiF
        return diff - piF
    }

    fun buildCampAnchors(map: MapBuildResult, out: MutableList<CampAnchor>) {
        out.clear()
        val from = Vec3()
        val to = Vec3()

        for (cp in map.coverPoints) {
            from.set(cp.x, cp.y + 1.32f, cp.z)
            var bestScore = -1f
            var bestYaw = atan2(-cp.x, -cp.z)
            var secondScore = -1f
            var secondYaw = bestYaw + 0.6f
            var totalDist = 0f
            var visibleCount = 0

            for (wp in map.waypoints) {
                val dx = wp.x - cp.x
                val dz = wp.z - cp.z
                val d = hypot(dx, dz)
                if (d < 4.5f) continue
                to.set(wp.x, wp.y + 1.35f, wp.z)
                if (Math3D.hasLineOfSight(from, to, map.colliders)) {
                    visibleCount++
                    totalDist += d
                    val centerBias = max(0.35f, 1.4f - hypot(wp.x, wp.z) / 36f)
                    val score = d * centerBias
                    val yaw = atan2(dx, dz)
                    if (score > bestScore) {
                        if (bestScore > 0f && abs(angleDiff(yaw, bestYaw)) > 0.42f) {
                            secondScore = bestScore
                            secondYaw = bestYaw
                        }
                        bestScore = score
                        bestYaw = yaw
                    } else if (score > secondScore && abs(angleDiff(yaw, bestYaw)) > 0.42f) {
                        secondScore = score
                        secondYaw = yaw
                    }
                }
            }

            if (secondScore < 0f) {
                secondYaw = bestYaw + if (cp.x < 0f) 0.52f else -0.52f
            }

            var blockedDirs = 0
            for (k in 0 until 8) {
                val ang = k * (piF * 0.25f)
                to.set(cp.x + sin(ang) * 1.65f, cp.y + 1.05f, cp.z + cos(ang) * 1.65f)
                if (!Math3D.hasLineOfSight(from, to, map.colliders)) {
                    blockedDirs++
                }
            }

            val avgRange = if (visibleCount > 0) totalDist / visibleCount else 10f
            val sightScore =
                visibleCount * 2.2f +
                    (if (cp.y > 1.5f) 3.5f else 0f) +
                    (if (blockedDirs in 1..4) 2.5f else 0f)
            out.add(
                CampAnchor(
                    pos = cp.clone(),
                    primaryYaw = bestYaw,
                    secondaryYaw = secondYaw,
                    sightScore = sightScore,
                    avgSightRange = avgRange,
                    hasNearbyCover = blockedDirs in 1..5,
                    isElevated = cp.y > 1.5f
                )
            )
        }
    }

    fun recordThreatZone(
        difficulty: BotDifficulty,
        elapsedClock: Float,
        threatZones: MutableList<ThreatZone>,
        attackerPos: Vec3,
        attackerId: String,
        victim: BotAgent,
        isKill: Boolean
    ) {
        if (difficulty == BotDifficulty.EASY) return
        val existing = threatZones.firstOrNull { z ->
            z.threatenedTeam == victim.team &&
                (victim.team != Team.FFA || z.attackerId == attackerId) &&
                z.attackerPos.distanceToSquared(attackerPos) < 42f
        }
        if (existing != null) {
            existing.dangerCount += if (isKill) 2 else 1
            existing.attackerPos.copyFrom(attackerPos)
            existing.victimPos.copyFrom(victim.position)
            existing.lastSeenTime = elapsedClock
        } else {
            if (threatZones.size >= 18) {
                threatZones.removeAt(0)
            }
            threatZones.add(
                ThreatZone(
                    attackerPos = attackerPos.clone(),
                    victimPos = victim.position.clone(),
                    threatenedTeam = victim.team,
                    attackerId = attackerId,
                    dangerCount = if (isKill) 2 else 1,
                    lastSeenTime = elapsedClock
                )
            )
        }
    }

    fun shouldStartCamping(bot: BotAgent, difficulty: BotDifficulty): Boolean {
        if (bot.aiRole == BotAiRole.CAMPER) {
            return when (difficulty) {
                BotDifficulty.EASY -> Random.nextFloat() < 0.28f
                BotDifficulty.NORMAL -> Random.nextFloat() < 0.72f
                BotDifficulty.HARD -> Random.nextFloat() < 0.86f
                BotDifficulty.VETERAN -> Random.nextFloat() < 0.92f
            }
        }
        if (bot.aiRole == BotAiRole.DEFENDER) {
            if (difficulty == BotDifficulty.HARD) return Random.nextFloat() < 0.35f
            if (difficulty == BotDifficulty.VETERAN) return Random.nextFloat() < 0.45f
            return false
        }
        return false
    }

    fun findNearestCampAnchor(pos: Vec3, campAnchors: List<CampAnchor>): CampAnchor? {
        var best: CampAnchor? = null
        var bestDist = 4.5f * 4.5f
        for (a in campAnchors) {
            val d = a.pos.distanceToSquared(pos)
            if (d < bestDist) {
                bestDist = d
                best = a
            }
        }
        return best
    }

    fun findRelevantThreat(
        bot: BotAgent,
        difficulty: BotDifficulty,
        elapsedClock: Float,
        threatZones: List<ThreatZone>
    ): ThreatZone? {
        if (difficulty == BotDifficulty.EASY) return null
        if (difficulty == BotDifficulty.NORMAL) {
            val p = bot.personalAmbushPos
            if (p != null && bot.personalAmbushHits >= 2 && elapsedClock - bot.personalAmbushTime < 20f) {
                return ThreatZone(
                    attackerPos = p,
                    victimPos = bot.position,
                    threatenedTeam = bot.team,
                    attackerId = "personal",
                    dangerCount = bot.personalAmbushHits,
                    lastSeenTime = bot.personalAmbushTime
                )
            }
            return null
        }

        val minDanger = if (difficulty == BotDifficulty.VETERAN) 1 else 2
        var best: ThreatZone? = null
        var bestScore = -1f
        for (z in threatZones) {
            if (z.threatenedTeam != bot.team) continue
            if (z.dangerCount < minDanger) continue
            val recency = max(0f, 1f - (elapsedClock - z.lastSeenTime) / 35f)
            val score = z.dangerCount * 2.5f + recency * 3f
            if (score > bestScore) {
                bestScore = score
                best = z
            }
        }
        if (best != null) return best

        val p = bot.personalAmbushPos
        if (p != null && bot.personalAmbushHits >= minDanger && elapsedClock - bot.personalAmbushTime < 26f) {
            return ThreatZone(
                attackerPos = p,
                victimPos = bot.position,
                threatenedTeam = bot.team,
                attackerId = "personal",
                dangerCount = bot.personalAmbushHits,
                lastSeenTime = bot.personalAmbushTime
            )
        }
        return null
    }

    fun computeCounterFlankPoint(bot: BotAgent, threat: ThreatZone, map: MapBuildResult): Vec3 {
        val dx = threat.attackerPos.x - bot.position.x
        val dz = threat.attackerPos.z - bot.position.z
        val len = max(1e-4f, hypot(dx, dz))
        val side = if (Random.nextFloat() < 0.5f) 1f else -1f
        val perpX = (-dz / len) * side
        val perpZ = (dx / len) * side
        val candidate = Vec3(
            Math3D.clamp(
                threat.attackerPos.x + perpX * 10.5f - (dx / len) * 4f,
                map.worldBounds.minX + 2.5f,
                map.worldBounds.maxX - 2.5f
            ),
            0f,
            Math3D.clamp(
                threat.attackerPos.z + perpZ * 10.5f - (dz / len) * 4f,
                map.worldBounds.minZ + 2.5f,
                map.worldBounds.maxZ - 2.5f
            )
        )
        candidate.y = Math3D.sampleSurfaceHeight(candidate.x, candidate.z, map.colliders, 4f)
        Math3D.resolveCircleMovement(candidate, 0.45f, 1.8f, map.colliders, map.worldBounds)
        return candidate
    }

    fun startTacticalSlide(bot: BotAgent, threatPos: Vec3) {
        val toThreatX = threatPos.x - bot.position.x
        val toThreatZ = threatPos.z - bot.position.z
        val len = max(1e-4f, hypot(toThreatX, toThreatZ))
        val perpX = -toThreatZ / len
        val perpZ = toThreatX / len
        val rushBias = if (
            bot.holdingMelee ||
            bot.weapon == WeaponId.MP5 ||
            bot.weapon == WeaponId.P90 ||
            bot.weapon == WeaponId.SHOTGUN
        ) 0.45f else -0.15f
        bot.slideDir.set(
            perpX * bot.strafeDir + (toThreatX / len) * rushBias,
            0f,
            perpZ * bot.strafeDir + (toThreatZ / len) * rushBias
        ).normalize()
        bot.slideTimer = 0.48f
        bot.slideCooldown = 2.8f + Random.nextFloat() * 1.4f
        bot.crouchTimer = 0f
    }

    fun steerAroundObstacles(
        pos: Vec3,
        dirX: Float,
        dirZ: Float,
        colliders: List<ColliderBox>
    ): Pair<Float, Float> {
        val probeDist = 2.2f
        probeFrom.set(pos.x, pos.y + 0.92f, pos.z)
        probeTo.set(pos.x + dirX * probeDist, pos.y + 0.92f, pos.z + dirZ * probeDist)
        if (Math3D.hasLineOfSight(probeFrom, probeTo, colliders)) {
            return dirX to dirZ
        }
        val angles = floatArrayOf(0.74f, -0.74f, 1.38f, -1.38f)
        for (ang in angles) {
            val c = cos(ang)
            val s = sin(ang)
            val rx = dirX * c - dirZ * s
            val rz = dirX * s + dirZ * c
            probeTo.set(pos.x + rx * probeDist, pos.y + 0.92f, pos.z + rz * probeDist)
            if (Math3D.hasLineOfSight(probeFrom, probeTo, colliders)) {
                return rx to rz
            }
        }
        return -dirZ to dirX
    }

    fun pickSmartWaypoint(
        bot: BotAgent,
        map: MapBuildResult,
        difficulty: BotDifficulty,
        elapsedClock: Float,
        campAnchors: List<CampAnchor>,
        threatZones: List<ThreatZone>
    ): Vec3 {
        val threat = findRelevantThreat(bot, difficulty, elapsedClock, threatZones)
        val rank = diffRank(difficulty)

        if ((bot.aiRole == BotAiRole.CAMPER ||
                (rank >= diffRank(BotDifficulty.HARD) && bot.aiRole == BotAiRole.DEFENDER)) &&
            campAnchors.isNotEmpty() &&
            Random.nextFloat() < (if (bot.aiRole == BotAiRole.CAMPER) 0.8f else 0.45f)
        ) {
            var bestAnchor: CampAnchor? = null
            var bestScore = Float.NEGATIVE_INFINITY
            val prefersLong = bot.weapon == WeaponId.AWP ||
                bot.weapon == WeaponId.AK47 ||
                bot.weapon == WeaponId.M4A1 ||
                bot.weapon == WeaponId.AK47_MYTHIC ||
                bot.weapon == WeaponId.AKS_TACTICAL

            for (a in campAnchors) {
                if (a.pos.distanceToSquared(bot.position) < 6f) continue
                var score = a.sightScore + Random.nextFloat() * 2.5f
                if (prefersLong && (a.avgSightRange > 14f || a.isElevated)) score += 3.0f
                if (!prefersLong && a.avgSightRange < 15f) score += 2.2f
                if (a.hasNearbyCover) score += 1.8f

                if (threat != null) {
                    val attackerEye = Vec3(
                        threat.attackerPos.x,
                        threat.attackerPos.y + 1.4f,
                        threat.attackerPos.z
                    )
                    val anchorEye = Vec3(a.pos.x, a.pos.y + 1.3f, a.pos.z)
                    if (Math3D.hasLineOfSight(anchorEye, attackerEye, map.colliders) &&
                        a.pos.distanceTo(threat.victimPos) < 8f
                    ) {
                        score -= 12f
                    }
                }
                if (score > bestScore) {
                    bestScore = score
                    bestAnchor = a
                }
            }
            if (bestAnchor != null) {
                return bestAnchor.pos.clone()
            }
        }

        val candidates = map.waypoints.filter { it.distanceToSquared(bot.position) > 9f }
        val pool = candidates.ifEmpty { map.waypoints }

        if (threat == null || difficulty == BotDifficulty.EASY) {
            return pool[Random.nextInt(pool.size)].clone()
        }

        var chosen = pool[0]
        var bestScore = Float.NEGATIVE_INFINITY
        val attackerEye = Vec3(
            threat.attackerPos.x,
            threat.attackerPos.y + 1.45f,
            threat.attackerPos.z
        )
        for (wp in pool) {
            var score = Random.nextFloat() * 6f
            val distToKillzone = wp.distanceTo(threat.victimPos)
            if (distToKillzone < 8f) {
                val wpEye = Vec3(wp.x, wp.y + 1.45f, wp.z)
                if (Math3D.hasLineOfSight(wpEye, attackerEye, map.colliders)) {
                    score -= if (difficulty == BotDifficulty.NORMAL) 7f else 18f
                }
            }
            if (score > bestScore) {
                bestScore = score
                chosen = wp
            }
        }
        return chosen.clone()
    }

    fun pickTacticalCoverPoint(
        bot: BotAgent,
        map: MapBuildResult,
        threatPos: Vec3,
        difficulty: BotDifficulty
    ): Vec3 {
        val coverPoints = map.coverPoints
        var best = coverPoints[0]
        var bestScore = Float.POSITIVE_INFINITY
        val threatEye = Vec3(threatPos.x, threatPos.y + 1.4f, threatPos.z)
        val coverEye = Vec3()

        for (i in coverPoints.indices) {
            val c = coverPoints[i]
            var score = bot.position.distanceTo(c) - threatPos.distanceTo(c) * 0.45f
            if (difficulty != BotDifficulty.EASY) {
                coverEye.set(c.x, c.y + 1.15f, c.z)
                val breaksLos = !Math3D.hasLineOfSight(coverEye, threatEye, map.colliders)
                if (breaksLos) score -= 14f
            }
            if (score < bestScore) {
                bestScore = score
                best = c
            }
        }
        return best
    }
}
