package com.example.strikezone.engine

import com.example.strikezone.model.WeaponId
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin
import kotlin.random.Random

enum class TracerStyle {
    PLAYER,
    ENEMY,
    MYTHIC
}

enum class MuzzleBlastStyle {
    TACTICAL_CROSS,
    HEAVY_BRAKE,
    WIDE_FIREBALL,
    COMPACT_SMG,
    MYTHIC_PLASMA
}

enum class CasingKind {
    RIFLE_BRASS,
    STEEL_762,
    SMG_9MM,
    SHOTGUN_RED,
    SNIPER_MAGNUM,
    HEAVY_50AE
}

enum class ParticleKind {
    CASING,
    SPARK,
    BLOOD,
    BLOOD_MIST,
    DEBRIS,
    SMOKE
}

class TracerItem {
    var active = false
    var age = 0f
    var maxAge = 0.09f
    val start = Vec3()
    val end = Vec3()
    var style = TracerStyle.PLAYER
    var width = 0.014f
    var streakFrac = 0.34f
    var hasVaporTrail = false
    var r = 1f
    var g = 0.88f
    var b = 0.48f
}

class ParticleItem(var kind: ParticleKind) {
    var active = false
    var age = 0f
    var maxAge = 0.6f
    var gravity = 9.8f
    var drag = 0f
    var isMythic = false
    var casingKind = CasingKind.RIFLE_BRASS
    val pos = Vec3()
    val vel = Vec3()
    val rot = Vec3()
    val rotVel = Vec3()
    var startScale = 1f
    var endScale = 1f
    var currentScale = 1f
    var alpha = 1f
    var baseAlpha = 1f
    var colorR = 1f
    var colorG = 0.8f
    var colorB = 0.35f
    var hasBounced = false
}

class MuzzleBlastItem {
    var active = false
    var age = 0f
    var maxAge = 0.065f
    var isMythic = false
    var style = MuzzleBlastStyle.TACTICAL_CROSS
    val pos = Vec3()
    val dir = Vec3(0f, 0f, -1f)
    val rot = Vec3()
    var baseScale = 1f
    var currentScale = 1f
    var plumeLength = 0.36f
    var plumeWidth = 0.14f
    var sideJetScale = 0f
    var hasShockRing = false
    var ringScale = 0.4f
    var alpha = 1f
    var tintR = 1f
    var tintG = 0.96f
    var tintB = 0.85f
    var isImpactFlash = false
}

class BulletDecalItem {
    var active = false
    var age = 0f
    var maxAge = 12f
    val pos = Vec3()
    val normal = Vec3(0f, 1f, 0f)
    var size = 0.11f
    var roll = 0f
    var alpha = 0.92f
}

class DiamondShardItem(val colorVariant: Int, val isSpike: Boolean) {
    var active = false
    var age = 0f
    var maxAge = 1.35f
    var baseScale = 1f
    var currentScale = 1f
    var alpha = 0.96f
    var emissivePulse = 1f
    val pos = Vec3()
    val vel = Vec3()
    val rot = Vec3()
    val rotVel = Vec3()
}

class VFXManager {
    val tracers: List<TracerItem> = List(48) { TracerItem() }
    val particles: List<ParticleItem> = List(220) { idx ->
        ParticleItem(
            when {
                idx < 32 -> ParticleKind.CASING
                idx < 72 -> ParticleKind.SMOKE
                else -> ParticleKind.SPARK
            }
        )
    }
    val blasts: List<MuzzleBlastItem> = List(14) { MuzzleBlastItem() }
    val bulletDecals: List<BulletDecalItem> = List(48) { BulletDecalItem() }
    val diamondShards: List<DiamondShardItem> = List(84) { idx ->
        DiamondShardItem(colorVariant = idx % 3, isSpike = idx % 2 != 0)
    }

    // 8 interactive water ripples packed as (worldX, worldY, worldZ, ageSec; age < 0 = inactive)
    val waterRipples = FloatArray(32) { idx -> if (idx % 4 == 3) -1f else 0f }
    private var nextRippleCursor = 0

    private var nextDecalCursor = 0
    private var nextBlastCursor = 0
    private var nextTracerCursor = 0
    private val tmpMid = Vec3()
    private val tmpFwd = Vec3()
    private val tmpUp = Vec3(0f, 1f, 0f)
    private val piF = PI.toFloat()

    private fun allocBlast(): MuzzleBlastItem {
        for (i in blasts.indices) {
            if (!blasts[i].active) return blasts[i]
        }
        val slot = blasts[nextBlastCursor]
        nextBlastCursor = (nextBlastCursor + 1) % blasts.size
        return slot
    }

    private fun allocDynamicParticle(): ParticleItem? {
        for (i in 72 until particles.size) {
            if (!particles[i].active) return particles[i]
        }
        return null
    }

    fun spawnMuzzleFlash(
        worldPos: Vec3,
        dir: Vec3?,
        mythic: Boolean = false,
        weaponId: WeaponId? = null
    ) {
        if (dir != null) {
            tmpFwd.copyFrom(dir).normalize()
        } else {
            tmpFwd.set(0f, 0f, -1f)
        }

        val effectiveMythic = mythic || weaponId == WeaponId.AK47_MYTHIC
        val slot = allocBlast()
        slot.active = true
        slot.age = 0f
        slot.isMythic = effectiveMythic
        slot.isImpactFlash = false
        slot.pos.copyFrom(worldPos)
        slot.dir.copyFrom(tmpFwd)
        slot.rot.set(0f, 0f, Random.nextFloat() * piF * 2f)
        slot.ringScale = 0.28f
        slot.alpha = 1f

        val sparkCount: Int
        val sparkSpeed: Float
        val sparkLife: Float
        val smokeCount: Int
        val smokeStart: Float
        val smokeEnd: Float
        val smokeAlpha: Float

        when {
            effectiveMythic -> {
                slot.style = MuzzleBlastStyle.MYTHIC_PLASMA
                slot.maxAge = 0.082f
                slot.baseScale = 0.88f + Random.nextFloat() * 0.24f
                slot.plumeLength = 0.48f + Random.nextFloat() * 0.14f
                slot.plumeWidth = 0.17f
                slot.sideJetScale = 0.24f
                slot.hasShockRing = true
                slot.tintR = 0.62f; slot.tintG = 0.90f; slot.tintB = 1.0f
                sparkCount = 15; sparkSpeed = 8.4f; sparkLife = 0.16f
                smokeCount = 2; smokeStart = 0.18f; smokeEnd = 0.44f; smokeAlpha = 0.26f
            }
            weaponId == WeaponId.AWP -> {
                // High-pressure .338 Lapua Magnum muzzle-brake blast + shockwave
                slot.style = MuzzleBlastStyle.WIDE_FIREBALL
                slot.maxAge = 0.095f
                slot.baseScale = 1.28f + Random.nextFloat() * 0.22f
                slot.plumeLength = 0.78f + Random.nextFloat() * 0.18f
                slot.plumeWidth = 0.24f
                slot.sideJetScale = 0.48f
                slot.hasShockRing = true
                slot.tintR = 1.0f; slot.tintG = 0.94f; slot.tintB = 0.76f
                sparkCount = 22; sparkSpeed = 11.5f; sparkLife = 0.20f
                smokeCount = 5; smokeStart = 0.28f; smokeEnd = 0.92f; smokeAlpha = 0.34f
            }
            weaponId == WeaponId.SHOTGUN -> {
                // Roaring wide 12-gauge fireball + dense burning powder embers
                slot.style = MuzzleBlastStyle.WIDE_FIREBALL
                slot.maxAge = 0.088f
                slot.baseScale = 1.18f + Random.nextFloat() * 0.26f
                slot.plumeLength = 0.62f + Random.nextFloat() * 0.16f
                slot.plumeWidth = 0.30f
                slot.sideJetScale = 0.18f
                slot.hasShockRing = true
                slot.tintR = 1.0f; slot.tintG = 0.82f; slot.tintB = 0.46f
                sparkCount = 24; sparkSpeed = 9.2f; sparkLife = 0.22f
                smokeCount = 6; smokeStart = 0.30f; smokeEnd = 0.98f; smokeAlpha = 0.38f
            }
            weaponId == WeaponId.AK47 -> {
                // Fierce 7.62 slant-brake orange-gold blast with dual side vents
                slot.style = MuzzleBlastStyle.HEAVY_BRAKE
                slot.maxAge = 0.068f
                slot.baseScale = 0.86f + Random.nextFloat() * 0.22f
                slot.plumeLength = 0.46f + Random.nextFloat() * 0.12f
                slot.plumeWidth = 0.17f
                slot.sideJetScale = 0.28f
                slot.hasShockRing = false
                slot.tintR = 1.0f; slot.tintG = 0.84f; slot.tintB = 0.48f
                sparkCount = 14; sparkSpeed = 8.0f; sparkLife = 0.15f
                smokeCount = 3; smokeStart = 0.20f; smokeEnd = 0.56f; smokeAlpha = 0.28f
            }
            weaponId == WeaponId.AKS_TACTICAL -> {
                // Punchy 5.45mm carbine flash with crisp side jets
                slot.style = MuzzleBlastStyle.HEAVY_BRAKE
                slot.maxAge = 0.060f
                slot.baseScale = 0.74f + Random.nextFloat() * 0.20f
                slot.plumeLength = 0.40f + Random.nextFloat() * 0.10f
                slot.plumeWidth = 0.15f
                slot.sideJetScale = 0.22f
                slot.hasShockRing = false
                slot.tintR = 1.0f; slot.tintG = 0.88f; slot.tintB = 0.56f
                sparkCount = 12; sparkSpeed = 7.4f; sparkLife = 0.13f
                smokeCount = 2; smokeStart = 0.18f; smokeEnd = 0.48f; smokeAlpha = 0.24f
            }
            weaponId == WeaponId.DEAGLE -> {
                // Big .50 AE hand cannon bright flash
                slot.style = MuzzleBlastStyle.HEAVY_BRAKE
                slot.maxAge = 0.072f
                slot.baseScale = 0.92f + Random.nextFloat() * 0.20f
                slot.plumeLength = 0.44f + Random.nextFloat() * 0.12f
                slot.plumeWidth = 0.19f
                slot.sideJetScale = 0.26f
                slot.hasShockRing = false
                slot.tintR = 1.0f; slot.tintG = 0.90f; slot.tintB = 0.58f
                sparkCount = 15; sparkSpeed = 7.8f; sparkLife = 0.16f
                smokeCount = 3; smokeStart = 0.22f; smokeEnd = 0.62f; smokeAlpha = 0.30f
            }
            weaponId == WeaponId.MP5 -> {
                // Tight low-signature 9mm submachine flash
                slot.style = MuzzleBlastStyle.COMPACT_SMG
                slot.maxAge = 0.046f
                slot.baseScale = 0.46f + Random.nextFloat() * 0.14f
                slot.plumeLength = 0.24f + Random.nextFloat() * 0.07f
                slot.plumeWidth = 0.10f
                slot.sideJetScale = 0f
                slot.hasShockRing = false
                slot.tintR = 0.95f; slot.tintG = 0.95f; slot.tintB = 1.0f
                sparkCount = 6; sparkSpeed = 5.6f; sparkLife = 0.09f
                smokeCount = 2; smokeStart = 0.12f; smokeEnd = 0.34f; smokeAlpha = 0.20f
            }
            weaponId == WeaponId.P90 -> {
                // Crisp high-velocity 5.7mm blue-white micro flash
                slot.style = MuzzleBlastStyle.COMPACT_SMG
                slot.maxAge = 0.048f
                slot.baseScale = 0.52f + Random.nextFloat() * 0.14f
                slot.plumeLength = 0.28f + Random.nextFloat() * 0.08f
                slot.plumeWidth = 0.11f
                slot.sideJetScale = 0.10f
                slot.hasShockRing = false
                slot.tintR = 0.88f; slot.tintG = 0.95f; slot.tintB = 1.0f
                sparkCount = 8; sparkSpeed = 7.2f; sparkLife = 0.10f
                smokeCount = 1; smokeStart = 0.13f; smokeEnd = 0.34f; smokeAlpha = 0.18f
            }
            else -> {
                // MK18 / M4A1 5.56mm crisp 4-prong tactical flash hider
                slot.style = MuzzleBlastStyle.TACTICAL_CROSS
                slot.maxAge = 0.056f
                slot.baseScale = 0.68f + Random.nextFloat() * 0.18f
                slot.plumeLength = 0.36f + Random.nextFloat() * 0.10f
                slot.plumeWidth = 0.13f
                slot.sideJetScale = 0.12f
                slot.hasShockRing = false
                slot.tintR = 1.0f; slot.tintG = 0.94f; slot.tintB = 0.76f
                sparkCount = 10; sparkSpeed = 7.4f; sparkLife = 0.12f
                smokeCount = 2; smokeStart = 0.16f; smokeEnd = 0.46f; smokeAlpha = 0.23f
            }
        }
        slot.currentScale = slot.baseScale

        spawnBurstSparks(
            pos = worldPos,
            normal = tmpFwd,
            count = sparkCount,
            speed = sparkSpeed,
            life = sparkLife,
            mythic = effectiveMythic,
            spread = if (weaponId == WeaponId.SHOTGUN) 0.95f else 0.52f,
            scale = if (weaponId == WeaponId.MP5 || weaponId == WeaponId.P90) 0.68f else 0.88f
        )
        spawnSmokePuff(
            pos = worldPos,
            normal = tmpFwd,
            count = smokeCount,
            startScale = smokeStart,
            endScale = smokeEnd,
            baseAlpha = smokeAlpha,
            r = if (effectiveMythic) 0.72f else 0.82f,
            g = if (effectiveMythic) 0.88f else 0.83f,
            b = if (effectiveMythic) 0.98f else 0.86f
        )
    }

    private fun spawnBurstSparks(
        pos: Vec3,
        normal: Vec3,
        count: Int,
        speed: Float,
        life: Float,
        mythic: Boolean,
        spread: Float = 0.85f,
        scale: Float = 0.85f
    ) {
        var spawned = 0
        while (spawned < count) {
            val p = allocDynamicParticle() ?: break
            p.kind = ParticleKind.SPARK
            p.isMythic = mythic
            p.active = true
            p.age = 0f
            p.maxAge = life * (0.62f + Random.nextFloat() * 0.72f)
            p.gravity = 11.5f
            p.drag = 2.8f
            p.startScale = scale * (0.65f + Random.nextFloat() * 0.6f)
            p.endScale = 0.18f
            p.currentScale = p.startScale
            p.baseAlpha = 0.98f
            p.alpha = 0.98f
            if (mythic) {
                p.colorR = 0.52f; p.colorG = 0.94f; p.colorB = 1.0f
            } else {
                p.colorR = 1.0f; p.colorG = 0.92f; p.colorB = 0.62f
            }
            p.pos.copyFrom(pos)
            val spd = speed * (0.55f + Random.nextFloat() * 0.85f)
            p.vel.set(
                normal.x * spd + (Random.nextFloat() - 0.5f) * spd * spread,
                normal.y * spd + (Random.nextFloat() - 0.35f) * spd * spread,
                normal.z * spd + (Random.nextFloat() - 0.5f) * spd * spread
            )
            p.rot.set(0f, 0f, 0f)
            p.rotVel.set(0f, 0f, 0f)
            spawned++
        }
    }

    private fun spawnDebrisChips(pos: Vec3, normal: Vec3, count: Int, speed: Float) {
        var spawned = 0
        while (spawned < count) {
            val p = allocDynamicParticle() ?: break
            p.kind = ParticleKind.DEBRIS
            p.isMythic = false
            p.active = true
            p.age = 0f
            p.maxAge = 0.38f + Random.nextFloat() * 0.36f
            p.gravity = 15.5f
            p.drag = 0.9f
            p.startScale = 0.55f + Random.nextFloat() * 0.85f
            p.endScale = p.startScale * 0.7f
            p.currentScale = p.startScale
            p.baseAlpha = 0.95f
            p.alpha = 0.95f
            val shade = 0.24f + Random.nextFloat() * 0.22f
            p.colorR = shade * 1.06f
            p.colorG = shade * 1.02f
            p.colorB = shade * 0.94f
            p.hasBounced = false
            p.pos.set(pos.x + normal.x * 0.02f, pos.y + normal.y * 0.02f, pos.z + normal.z * 0.02f)
            val spd = speed * (0.45f + Random.nextFloat() * 0.85f)
            p.vel.set(
                normal.x * spd + (Random.nextFloat() - 0.5f) * spd * 1.15f,
                normal.y * spd + 0.9f + Random.nextFloat() * spd * 0.85f,
                normal.z * spd + (Random.nextFloat() - 0.5f) * spd * 1.15f
            )
            p.rot.set(Random.nextFloat() * 6f, Random.nextFloat() * 6f, Random.nextFloat() * 6f)
            p.rotVel.set(
                (Random.nextFloat() - 0.5f) * 26f,
                (Random.nextFloat() - 0.5f) * 26f,
                (Random.nextFloat() - 0.5f) * 26f
            )
            spawned++
        }
    }

    private fun spawnSmokePuff(
        pos: Vec3,
        normal: Vec3,
        count: Int,
        startScale: Float,
        endScale: Float,
        baseAlpha: Float = 0.34f,
        r: Float = 0.82f,
        g: Float = 0.84f,
        b: Float = 0.88f,
        lifeMin: Float = 0.36f,
        lifeRange: Float = 0.32f
    ) {
        var spawned = 0
        for (i in 32 until 72) {
            if (spawned >= count) break
            val p = particles[i]
            if (p.active) continue
            p.kind = ParticleKind.SMOKE
            p.active = true
            p.age = 0f
            p.maxAge = lifeMin + Random.nextFloat() * lifeRange
            p.gravity = -0.75f
            p.drag = 2.4f
            p.startScale = startScale * (0.85f + Random.nextFloat() * 0.3f)
            p.endScale = endScale * (0.85f + Random.nextFloat() * 0.4f)
            p.currentScale = p.startScale
            p.baseAlpha = baseAlpha
            p.alpha = baseAlpha
            p.colorR = r; p.colorG = g; p.colorB = b
            val push = 0.06f + Random.nextFloat() * 0.14f
            p.pos.set(pos.x + normal.x * push, pos.y + normal.y * push, pos.z + normal.z * push)
            p.rot.set(0f, 0f, Random.nextFloat() * piF * 2f)
            p.vel.set(
                normal.x * (0.85f + Random.nextFloat() * 0.9f) + (Random.nextFloat() - 0.5f) * 0.85f,
                normal.y * 0.65f + 0.35f + Random.nextFloat() * 0.55f,
                normal.z * (0.85f + Random.nextFloat() * 0.9f) + (Random.nextFloat() - 0.5f) * 0.85f
            )
            p.rotVel.set(0f, 0f, (Random.nextFloat() - 0.5f) * 2.4f)
            spawned++
        }
    }

    private fun spawnBulletDecal(point: Vec3, normal: Vec3, weaponId: WeaponId?) {
        val d = bulletDecals[nextDecalCursor]
        nextDecalCursor = (nextDecalCursor + 1) % bulletDecals.size
        d.active = true
        d.age = 0f
        d.maxAge = 12f
        d.pos.set(point.x + normal.x * 0.016f, point.y + normal.y * 0.016f, point.z + normal.z * 0.016f)
        d.normal.copyFrom(normal).normalize()
        d.roll = Random.nextFloat() * piF * 2f
        d.alpha = 0.92f
        d.size = when (weaponId) {
            WeaponId.AWP -> 0.18f
            WeaponId.DEAGLE, WeaponId.AK47, WeaponId.AK47_MYTHIC -> 0.135f
            WeaponId.SHOTGUN -> 0.085f
            WeaponId.MP5, WeaponId.P90 -> 0.082f
            else -> 0.105f
        } * (0.88f + Random.nextFloat() * 0.24f)
    }

    fun spawnTracer(
        start: Vec3,
        end: Vec3,
        style: TracerStyle,
        weaponId: WeaponId? = null
    ) {
        val len = start.distanceTo(end)
        if (len < 0.15f) return
        val slot = tracers.firstOrNull { !it.active } ?: run {
            val s = tracers[nextTracerCursor]
            nextTracerCursor = (nextTracerCursor + 1) % tracers.size
            s
        }
        slot.active = true
        slot.age = 0f
        slot.start.copyFrom(start)
        slot.end.copyFrom(end)
        slot.style = style
        slot.hasVaporTrail = false

        when {
            style == TracerStyle.MYTHIC || weaponId == WeaponId.AK47_MYTHIC -> {
                slot.maxAge = 0.13f
                slot.width = 0.018f
                slot.streakFrac = 0.46f
                slot.hasVaporTrail = true
                slot.r = 0.56f; slot.g = 0.42f; slot.b = 1.0f
            }
            style == TracerStyle.ENEMY -> {
                slot.maxAge = 0.095f
                slot.width = 0.013f
                slot.streakFrac = 0.36f
                slot.r = 1.0f; slot.g = 0.36f; slot.b = 0.16f
            }
            weaponId == WeaponId.AWP -> {
                slot.maxAge = 0.48f
                slot.width = 0.022f
                slot.streakFrac = 0.62f
                slot.hasVaporTrail = true
                slot.r = 1.0f; slot.g = 0.94f; slot.b = 0.72f
            }
            weaponId == WeaponId.SHOTGUN -> {
                slot.maxAge = 0.068f
                slot.width = 0.009f
                slot.streakFrac = 0.28f
                slot.r = 1.0f; slot.g = 0.72f; slot.b = 0.28f
            }
            weaponId == WeaponId.AK47 || weaponId == WeaponId.DEAGLE -> {
                slot.maxAge = 0.095f
                slot.width = 0.015f
                slot.streakFrac = 0.38f
                slot.r = 1.0f; slot.g = 0.76f; slot.b = 0.28f
            }
            weaponId == WeaponId.P90 -> {
                slot.maxAge = 0.068f
                slot.width = 0.009f
                slot.streakFrac = 0.34f
                slot.r = 0.84f; slot.g = 0.96f; slot.b = 1.0f
            }
            weaponId == WeaponId.MP5 -> {
                slot.maxAge = 0.072f
                slot.width = 0.0095f
                slot.streakFrac = 0.30f
                slot.r = 1.0f; slot.g = 0.92f; slot.b = 0.68f
            }
            else -> {
                // MK18 / M4A1 / AKS crisp 5.56 golden needle streak
                slot.maxAge = 0.085f
                slot.width = 0.012f
                slot.streakFrac = 0.36f
                slot.r = 1.0f; slot.g = 0.88f; slot.b = 0.48f
            }
        }
    }

    fun spawnShellCasing(
        worldPos: Vec3,
        rightDir: Vec3,
        upDir: Vec3,
        weaponId: WeaponId? = null
    ) {
        val slot = particles.subList(0, 32).firstOrNull { !it.active } ?: return
        slot.kind = ParticleKind.CASING
        slot.active = true
        slot.age = 0f
        slot.maxAge = 1.35f
        slot.gravity = 13.0f
        slot.drag = 0.15f
        slot.startScale = 1f
        slot.endScale = 1f
        slot.currentScale = 1f
        slot.baseAlpha = 1f
        slot.alpha = 1f
        slot.hasBounced = false
        slot.casingKind = when (weaponId) {
            WeaponId.SHOTGUN -> CasingKind.SHOTGUN_RED
            WeaponId.AWP -> CasingKind.SNIPER_MAGNUM
            WeaponId.AK47, WeaponId.AK47_MYTHIC -> CasingKind.STEEL_762
            WeaponId.MP5, WeaponId.P90 -> CasingKind.SMG_9MM
            WeaponId.DEAGLE -> CasingKind.HEAVY_50AE
            else -> CasingKind.RIFLE_BRASS
        }
        slot.pos.copyFrom(worldPos)
        slot.rot.set(Random.nextFloat() * 3f, Random.nextFloat() * 3f, Random.nextFloat() * 3f)
        val rSpeed = when (weaponId) {
            WeaponId.SHOTGUN -> 1.45f + Random.nextFloat() * 0.65f
            WeaponId.AWP -> 1.25f + Random.nextFloat() * 0.55f
            else -> 1.85f + Random.nextFloat() * 0.95f
        }
        val uSpeed = 1.35f + Random.nextFloat() * 0.65f
        slot.vel.set(
            rightDir.x * rSpeed + upDir.x * uSpeed,
            rightDir.y * rSpeed + upDir.y * uSpeed,
            rightDir.z * rSpeed + upDir.z * uSpeed
        )
        slot.rotVel.set(16f + Random.nextFloat() * 16f, 12f + Random.nextFloat() * 14f, 18f + Random.nextFloat() * 10f)
    }

    fun spawnImpact(
        point: Vec3,
        normal: Vec3,
        isBodyHit: Boolean,
        mythic: Boolean = false,
        weaponId: WeaponId? = null,
        isHeadshot: Boolean = false
    ) {
        if (isBodyHit) {
            if (mythic || weaponId == WeaponId.AK47_MYTHIC) {
                spawnBurstSparks(point, normal, if (isHeadshot) 16 else 10, 5.2f, 0.24f, mythic = true, spread = 1.15f)
                spawnSmokePuff(point, normal, 2, 0.18f, 0.52f, baseAlpha = 0.34f, r = 0.48f, g = 0.85f, b = 1.0f, lifeMin = 0.22f, lifeRange = 0.16f)
                return
            }
            // Soft organic crimson hit mist billboard(s)
            spawnSmokePuff(
                pos = point,
                normal = normal,
                count = if (isHeadshot) 3 else 2,
                startScale = if (isHeadshot) 0.20f else 0.14f,
                endScale = if (isHeadshot) 0.66f else 0.44f,
                baseAlpha = if (isHeadshot) 0.56f else 0.42f,
                r = 0.52f, g = 0.04f, b = 0.05f,
                lifeMin = 0.22f, lifeRange = 0.18f
            )
            // Fine velocity-aligned droplet streaks (no chunky cubes)
            val drops = if (isHeadshot) 14 else 9
            var spawned = 0
            while (spawned < drops) {
                val p = allocDynamicParticle() ?: break
                p.kind = ParticleKind.BLOOD
                p.isMythic = false
                p.active = true
                p.age = 0f
                p.maxAge = 0.20f + Random.nextFloat() * 0.18f
                p.gravity = 12.5f
                p.drag = 2.6f
                p.startScale = 0.72f + Random.nextFloat() * 0.55f
                p.endScale = 0.22f
                p.currentScale = p.startScale
                p.baseAlpha = 0.90f
                p.alpha = 0.90f
                p.colorR = 0.58f + Random.nextFloat() * 0.18f
                p.colorG = 0.03f
                p.colorB = 0.04f
                p.pos.copyFrom(point)
                val spd = (if (isHeadshot) 4.4f else 3.2f) * (0.55f + Random.nextFloat() * 0.85f)
                p.vel.set(
                    normal.x * spd + (Random.nextFloat() - 0.5f) * spd * 1.25f,
                    normal.y * spd + 0.6f + Random.nextFloat() * spd * 0.9f,
                    normal.z * spd + (Random.nextFloat() - 0.5f) * spd * 1.25f
                )
                spawned++
            }
            return
        }

        // Surface impact: crisp contact spark flash + bullet-hole decal + ricochet needle sparks + debris + dust plume
        val isHeavy = weaponId == WeaponId.AWP || weaponId == WeaponId.DEAGLE || weaponId == WeaponId.AK47
        val effectiveMythic = mythic || weaponId == WeaponId.AK47_MYTHIC

        spawnBulletDecal(point, normal, weaponId)

        val flash = allocBlast()
        flash.active = true
        flash.age = 0f
        flash.maxAge = if (isHeavy) 0.058f else 0.042f
        flash.isMythic = effectiveMythic
        flash.isImpactFlash = true
        flash.style = if (effectiveMythic) MuzzleBlastStyle.MYTHIC_PLASMA else MuzzleBlastStyle.TACTICAL_CROSS
        flash.pos.set(point.x + normal.x * 0.03f, point.y + normal.y * 0.03f, point.z + normal.z * 0.03f)
        flash.dir.copyFrom(normal).normalize()
        flash.rot.set(0f, 0f, Random.nextFloat() * piF * 2f)
        flash.baseScale = when {
            weaponId == WeaponId.AWP -> 0.56f
            isHeavy -> 0.42f
            weaponId == WeaponId.SHOTGUN -> 0.24f
            else -> 0.30f
        }
        flash.currentScale = flash.baseScale
        flash.plumeLength = 0f
        flash.sideJetScale = 0f
        flash.hasShockRing = false
        flash.alpha = 0.95f
        flash.tintR = if (effectiveMythic) 0.6f else 1.0f
        flash.tintG = if (effectiveMythic) 0.92f else 0.88f
        flash.tintB = if (effectiveMythic) 1.0f else 0.56f

        val sparkCnt = when {
            weaponId == WeaponId.AWP -> 16
            effectiveMythic -> 13
            isHeavy -> 11
            weaponId == WeaponId.SHOTGUN -> 5
            else -> 8
        }
        spawnBurstSparks(point, normal, sparkCnt, if (isHeavy) 6.2f else 4.9f, 0.22f, effectiveMythic, spread = 1.15f, scale = 0.78f)
        spawnDebrisChips(point, normal, if (weaponId == WeaponId.SHOTGUN) 2 else if (isHeavy) 6 else 4, if (isHeavy) 4.4f else 3.2f)
        spawnSmokePuff(
            pos = point,
            normal = normal,
            count = if (weaponId == WeaponId.AWP) 4 else if (weaponId == WeaponId.SHOTGUN) 1 else 2,
            startScale = if (isHeavy) 0.28f else 0.20f,
            endScale = if (weaponId == WeaponId.AWP) 1.15f else if (isHeavy) 0.85f else 0.66f,
            baseAlpha = if (isHeavy) 0.40f else 0.30f,
            r = 0.76f, g = 0.74f, b = 0.70f,
            lifeMin = 0.38f, lifeRange = 0.36f
        )
    }

    fun spawnCrystalFreezeBurst(worldPos: Vec3) {
        tmpMid.set(worldPos.x, worldPos.y + 1.05f, worldPos.z)
        spawnBurstSparks(tmpMid, tmpUp, 14, 4.4f, 0.34f, true)
    }

    fun spawnCrystalCrackSparks(
        worldPos: Vec3,
        crouchAmount: Float = 0f,
        isSliding: Boolean = false
    ) {
        val coreY = when {
            isSliding -> worldPos.y + 0.68f
            crouchAmount > 0.1f -> worldPos.y + (1.05f - crouchAmount * 0.22f)
            else -> worldPos.y + 1.05f
        }
        tmpMid.set(worldPos.x, coreY, worldPos.z)
        spawnMuzzleFlash(tmpMid, tmpUp, true, WeaponId.AK47_MYTHIC)
        spawnBurstSparks(tmpMid, tmpUp, 18, 5.6f, 0.38f, true)

        var splinters = 0
        for (i in diamondShards.indices) {
            if (splinters >= 7) break
            val shard = diamondShards[i]
            if (shard.active) continue
            shard.active = true
            shard.age = 0f
            shard.maxAge = 0.68f + Random.nextFloat() * 0.25f
            shard.baseScale = 0.42f + Random.nextFloat() * 0.34f
            shard.currentScale = shard.baseScale
            shard.alpha = 0.96f
            shard.emissivePulse = 2.2f

            val ang = Random.nextFloat() * piF * 2f
            val rOff = 0.18f + Random.nextFloat() * 0.16f
            shard.pos.set(
                worldPos.x + cos(ang) * rOff,
                coreY + (Random.nextFloat() - 0.35f) * 0.55f,
                worldPos.z + sin(ang) * rOff
            )
            shard.rot.set(
                Random.nextFloat() * piF * 2f,
                Random.nextFloat() * piF * 2f,
                Random.nextFloat() * piF * 2f
            )
            val spd = 3.2f + Random.nextFloat() * 2.8f
            shard.vel.set(cos(ang) * spd, 1.2f + Random.nextFloat() * 2.2f, sin(ang) * spd)
            shard.rotVel.set(
                (Random.nextFloat() - 0.5f) * 20f,
                (Random.nextFloat() - 0.5f) * 20f,
                (Random.nextFloat() - 0.5f) * 20f
            )
            splinters++
        }
    }

    fun spawnDiamondShatter(
        worldPos: Vec3,
        crouchAmount: Float = 0f,
        isSliding: Boolean = false
    ) {
        val maxBodyH = when {
            isSliding -> 0.98f
            crouchAmount > 0.1f -> 1.62f - crouchAmount * 0.28f
            else -> 1.62f
        }
        val coreY = worldPos.y + maxBodyH * 0.58f
        tmpMid.set(worldPos.x, coreY, worldPos.z)
        spawnMuzzleFlash(tmpMid, tmpUp, true, WeaponId.AK47_MYTHIC)
        spawnBurstSparks(tmpMid, tmpUp, 22, 6.8f, 0.42f, true)

        var spawned = 0
        for (i in diamondShards.indices) {
            if (spawned >= 44) break
            val shard = diamondShards[i]
            if (shard.active) continue
            shard.active = true
            shard.age = 0f
            shard.maxAge = 1.25f + Random.nextFloat() * 0.55f
            shard.baseScale = 0.65f + Random.nextFloat() * 0.92f
            shard.currentScale = shard.baseScale
            shard.alpha = 0.98f
            shard.emissivePulse = 2.15f

            val heightFrac = Random.nextFloat()
            val bodyY = worldPos.y + 0.14f + heightFrac * maxBodyH
            val spreadR = if (heightFrac > 0.78f) 0.18f else 0.34f
            val angle = Random.nextFloat() * piF * 2f
            shard.pos.set(
                worldPos.x + cos(angle) * Random.nextFloat() * spreadR,
                bodyY,
                worldPos.z + sin(angle) * Random.nextFloat() * spreadR
            )
            shard.rot.set(
                Random.nextFloat() * piF * 2f,
                Random.nextFloat() * piF * 2f,
                Random.nextFloat() * piF * 2f
            )
            val horizSpeed = 1.4f + Random.nextFloat() * 3.8f
            val upBurst = 0.8f + heightFrac * 2.4f + Random.nextFloat() * 2.6f
            shard.vel.set(cos(angle) * horizSpeed, upBurst, sin(angle) * horizSpeed)
            shard.rotVel.set(
                (Random.nextFloat() - 0.5f) * 18f,
                (Random.nextFloat() - 0.5f) * 18f,
                (Random.nextFloat() - 0.5f) * 18f
            )
            spawned++
        }
    }

    fun update(dt: Float, onCasingBounce: (() -> Unit)? = null) {
        for (i in blasts.indices) {
            val b = blasts[i]
            if (!b.active) continue
            b.age += dt
            if (b.age >= b.maxAge) {
                b.active = false
                continue
            }
            val t = b.age / b.maxAge
            val inv = 1f - t
            // Punchy exponential flash decay with slight initial expansion
            b.currentScale = b.baseScale * (0.88f + t * 0.42f)
            b.ringScale = 0.28f + (1f - inv * inv) * 2.15f
            b.alpha = inv * inv
        }

        for (i in tracers.indices) {
            val t = tracers[i]
            if (!t.active) continue
            t.age += dt
            if (t.age >= t.maxAge) {
                t.active = false
            }
        }

        for (i in bulletDecals.indices) {
            val d = bulletDecals[i]
            if (!d.active) continue
            d.age += dt
            if (d.age >= d.maxAge) {
                d.active = false
                continue
            }
            val rem = d.maxAge - d.age
            d.alpha = if (rem < 2.5f) (rem / 2.5f) * 0.92f else 0.92f
        }

        for (i in particles.indices) {
            val p = particles[i]
            if (!p.active) continue
            p.age += dt
            if (p.age >= p.maxAge) {
                p.active = false
                continue
            }
            val t = p.age / p.maxAge
            if (p.drag > 0f) {
                val damp = max(0f, 1f - p.drag * dt)
                p.vel.x *= damp
                p.vel.y *= damp
                p.vel.z *= damp
            }
            p.vel.y -= p.gravity * dt
            p.pos.addScaled(p.vel, dt)

            when (p.kind) {
                ParticleKind.SMOKE, ParticleKind.BLOOD_MIST -> {
                    p.rot.z += p.rotVel.z * dt
                    val ease = 1f - (1f - t) * (1f - t)
                    p.currentScale = Math3D.lerp(p.startScale, p.endScale, ease)
                    val fadeIn = if (t < 0.14f) t / 0.14f else 1f
                    p.alpha = p.baseAlpha * fadeIn * (1f - t)
                }
                ParticleKind.SPARK -> {
                    p.currentScale = Math3D.lerp(p.startScale, p.endScale, t)
                    p.alpha = p.baseAlpha * (1f - t * t)
                    if (!p.isMythic) {
                        // Incandescent cooling curve: white-hot -> gold -> deep orange ember
                        p.colorR = 1.0f
                        p.colorG = Math3D.lerp(0.95f, 0.32f, t)
                        p.colorB = Math3D.lerp(0.72f, 0.04f, minOf(1f, t * 1.6f))
                    }
                }
                ParticleKind.BLOOD -> {
                    p.currentScale = Math3D.lerp(p.startScale, p.endScale, t)
                    p.alpha = p.baseAlpha * (1f - t)
                }
                ParticleKind.DEBRIS -> {
                    p.rot.x += p.rotVel.x * dt
                    p.rot.y += p.rotVel.y * dt
                    p.rot.z += p.rotVel.z * dt
                    p.currentScale = Math3D.lerp(p.startScale, p.endScale, t)
                    if (p.pos.y < 0.02f) {
                        p.pos.y = 0.02f
                        p.vel.y = abs(p.vel.y) * 0.30f
                        p.vel.x *= 0.52f
                        p.vel.z *= 0.52f
                    }
                    p.alpha = if (t > 0.7f) p.baseAlpha * (1f - (t - 0.7f) / 0.3f) else p.baseAlpha
                }
                ParticleKind.CASING -> {
                    p.rot.x += p.rotVel.x * dt
                    p.rot.y += p.rotVel.y * dt
                    p.rot.z += p.rotVel.z * dt
                    if (p.pos.y < 0.025f) {
                        p.pos.y = 0.025f
                        if (!p.hasBounced) {
                            p.hasBounced = true
                            onCasingBounce?.invoke()
                        }
                        p.vel.y = abs(p.vel.y) * 0.34f
                        p.vel.x *= 0.58f
                        p.vel.z *= 0.58f
                        p.rotVel.x *= 0.65f
                        p.rotVel.y *= 0.65f
                        p.rotVel.z *= 0.65f
                    }
                }
            }
        }

        for (i in diamondShards.indices) {
            val s = diamondShards[i]
            if (!s.active) continue
            s.age += dt
            if (s.age >= s.maxAge) {
                s.active = false
                continue
            }
            val t = s.age / s.maxAge
            s.vel.y -= 18.5f * dt
            s.pos.addScaled(s.vel, dt)
            s.rot.x += s.rotVel.x * dt
            s.rot.y += s.rotVel.y * dt
            s.rot.z += s.rotVel.z * dt
            if (s.pos.y < 0.06f) {
                s.pos.y = 0.06f
                s.vel.y = abs(s.vel.y) * 0.42f
                s.vel.x *= 0.72f
                s.vel.z *= 0.72f
                s.rotVel.set(s.rotVel.x * 0.75f, s.rotVel.y * 0.75f, s.rotVel.z * 0.75f)
            }
            val fadeOut = if (t > 0.65f) max(0f, 1f - (t - 0.65f) / 0.35f) else 1f
            s.alpha = 0.96f * fadeOut
            s.emissivePulse = (1.65f + sin(s.age * 16f + i) * 0.45f) * fadeOut
            s.currentScale = s.baseScale * (0.25f + 0.75f * fadeOut)
        }
        for (i in 0 until 8) {
            val ageIdx = i * 4 + 3
            val age = waterRipples[ageIdx]
            if (age >= 0f) {
                val next = age + dt
                waterRipples[ageIdx] = if (next > 1.85f) -1f else next
            }
        }
    }

    fun spawnWaterRipple(x: Float, y: Float, z: Float, countDroplets: Int = 6, strength: Float = 1f) {
        val base = nextRippleCursor * 4
        nextRippleCursor = (nextRippleCursor + 1) % 8
        waterRipples[base] = x
        waterRipples[base + 1] = y
        waterRipples[base + 2] = z
        waterRipples[base + 3] = 0f

        // Fine translucent sparkling water splash droplets (reuses velocity-aligned streak path)
        for (i in 0 until countDroplets) {
            val slot = allocDynamicParticle() ?: break
            slot.kind = ParticleKind.BLOOD
            slot.active = true
            slot.age = 0f
            slot.maxAge = 0.24f + Random.nextFloat() * 0.18f
            slot.gravity = 11.5f
            slot.drag = 0.9f
            slot.isMythic = false
            slot.hasBounced = true
            val ang = Random.nextFloat() * piF * 2f
            val hSpd = (0.85f + Random.nextFloat() * 1.85f) * strength
            slot.pos.set(x + cos(ang) * 0.09f, y + 0.04f, z + sin(ang) * 0.09f)
            slot.vel.set(cos(ang) * hSpd, (1.45f + Random.nextFloat() * 2.15f) * strength, sin(ang) * hSpd)
            slot.rot.set(0f, 0f, 0f)
            slot.rotVel.set(0f, 0f, 0f)
            slot.startScale = (0.48f + Random.nextFloat() * 0.45f) * strength
            slot.endScale = 0.14f
            slot.currentScale = slot.startScale
            slot.baseAlpha = 0.62f
            slot.alpha = 0.62f
            slot.colorR = 0.84f
            slot.colorG = 0.91f
            slot.colorB = 0.98f
        }
    }

    fun clear() {
        blasts.forEach { it.active = false }
        tracers.forEach { it.active = false }
        bulletDecals.forEach { it.active = false }
        particles.forEach { it.active = false }
        diamondShards.forEach { it.active = false }
        for (i in 0 until 8) waterRipples[i * 4 + 3] = -1f
    }
}
