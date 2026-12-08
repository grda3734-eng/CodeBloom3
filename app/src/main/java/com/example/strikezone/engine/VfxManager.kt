package com.example.strikezone.engine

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

enum class ParticleKind {
    CASING,
    SPARK,
    BLOOD,
    SMOKE
}

class TracerItem {
    var active = false
    var age = 0f
    var maxAge = 0.08f
    val start = Vec3()
    val end = Vec3()
    var style = TracerStyle.PLAYER
}

class ParticleItem(var kind: ParticleKind) {
    var active = false
    var age = 0f
    var maxAge = 0.6f
    var gravity = 9.8f
    var isMythic = false
    val pos = Vec3()
    val vel = Vec3()
    val rot = Vec3()
    val rotVel = Vec3()
    var startScale = 1f
    var endScale = 1f
    var currentScale = 1f
    var alpha = 1f
    var hasBounced = false
}

class MuzzleBlastItem {
    var active = false
    var age = 0f
    var maxAge = 0.085f
    var isMythic = false
    val pos = Vec3()
    val rot = Vec3()
    var baseScale = 1f
    var currentScale = 1f
    var ringScale = 0.6f
    var alpha = 1f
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
    val tracers: List<TracerItem> = List(36) { TracerItem() }
    val particles: List<ParticleItem> = List(140) { idx ->
        ParticleItem(
            when {
                idx < 24 -> ParticleKind.CASING
                idx >= 104 -> ParticleKind.SMOKE
                else -> ParticleKind.SPARK
            }
        )
    }
    val blasts: List<MuzzleBlastItem> = List(8) { MuzzleBlastItem() }
    val diamondShards: List<DiamondShardItem> = List(84) { idx ->
        DiamondShardItem(colorVariant = idx % 3, isSpike = idx % 2 != 0)
    }

    private val tmpMid = Vec3()
    private val tmpFwd = Vec3()
    private val tmpUp = Vec3(0f, 1f, 0f)
    private val piF = PI.toFloat()

    fun spawnMuzzleFlash(worldPos: Vec3, dir: Vec3?, mythic: Boolean = false) {
        val slot = blasts.firstOrNull { !it.active } ?: blasts[0]
        slot.active = true
        slot.age = 0f
        slot.maxAge = if (mythic) 0.11f else 0.085f
        slot.isMythic = mythic
        slot.pos.copyFrom(worldPos)
        slot.rot.set(
            Random.nextFloat() * piF,
            Random.nextFloat() * piF,
            Random.nextFloat() * piF
        )
        slot.baseScale = (if (mythic) 1.08f else 0.85f) + Random.nextFloat() * 0.35f
        slot.currentScale = slot.baseScale
        slot.ringScale = 0.6f
        slot.alpha = 1f

        if (dir != null) {
            tmpFwd.copyFrom(dir).normalize()
        } else {
            tmpFwd.set(0f, 0f, -1f)
        }

        spawnBurstSparks(
            worldPos,
            tmpFwd,
            if (mythic) 12 else 10,
            if (mythic) 7.2f else 6.5f,
            0.14f,
            mythic
        )
        spawnSmokePuff(worldPos, tmpFwd, 3, 0.35f, 0.55f)
    }

    private fun spawnBurstSparks(
        pos: Vec3,
        normal: Vec3,
        count: Int,
        speed: Float,
        life: Float,
        mythic: Boolean
    ) {
        var spawned = 0
        for (i in particles.indices) {
            if (spawned >= count) break
            val p = particles[i]
            if (p.kind != ParticleKind.SPARK && p.kind != ParticleKind.BLOOD) continue
            if (p.active) continue
            p.kind = ParticleKind.SPARK
            p.isMythic = mythic
            p.active = true
            p.age = 0f
            p.maxAge = life * (0.75f + Random.nextFloat() * 0.5f)
            p.gravity = 9.0f
            p.startScale = 0.85f
            p.endScale = 0.15f
            p.currentScale = 0.9f
            p.alpha = 0.96f
            p.pos.copyFrom(pos)
            p.vel.set(
                normal.x * speed + (Random.nextFloat() - 0.5f) * speed * 0.85f,
                normal.y * speed + (Random.nextFloat() - 0.3f) * speed * 0.85f,
                normal.z * speed + (Random.nextFloat() - 0.5f) * speed * 0.85f
            )
            p.rot.set(Random.nextFloat() * 3f, Random.nextFloat() * 3f, Random.nextFloat() * 3f)
            p.rotVel.set(0f, 0f, 0f)
            spawned++
        }
    }

    private fun spawnSmokePuff(
        pos: Vec3,
        normal: Vec3,
        count: Int,
        startScale: Float,
        endScale: Float
    ) {
        var spawned = 0
        for (i in particles.indices) {
            if (spawned >= count) break
            val p = particles[i]
            if (p.kind != ParticleKind.SMOKE || p.active) continue
            p.active = true
            p.age = 0f
            p.maxAge = 0.38f + Random.nextFloat() * 0.24f
            p.gravity = -1.2f
            p.startScale = startScale
            p.endScale = endScale + Random.nextFloat() * 0.35f
            p.currentScale = startScale
            p.alpha = 0.42f
            val push = 0.08f + Random.nextFloat() * 0.14f
            p.pos.set(pos.x + normal.x * push, pos.y + normal.y * push, pos.z + normal.z * push)
            p.rot.set(0f, 0f, Random.nextFloat() * piF * 2f)
            p.vel.set(
                normal.x * 1.1f + (Random.nextFloat() - 0.5f) * 0.7f,
                0.45f + Random.nextFloat() * 0.6f,
                normal.z * 1.1f + (Random.nextFloat() - 0.5f) * 0.7f
            )
            p.rotVel.set(0f, 0f, (Random.nextFloat() - 0.5f) * 3.0f)
            spawned++
        }
    }

    fun spawnTracer(start: Vec3, end: Vec3, style: TracerStyle) {
        val len = start.distanceTo(end)
        if (len < 0.1f) return
        val slot = tracers.firstOrNull { !it.active } ?: tracers[0]
        slot.active = true
        slot.age = 0f
        slot.maxAge = if (style == TracerStyle.MYTHIC) 0.11f else 0.075f
        slot.start.copyFrom(start)
        slot.end.copyFrom(end)
        slot.style = style
    }

    fun spawnShellCasing(worldPos: Vec3, rightDir: Vec3, upDir: Vec3) {
        val slot = particles.firstOrNull { it.kind == ParticleKind.CASING && !it.active } ?: return
        slot.active = true
        slot.age = 0f
        slot.maxAge = 1.1f
        slot.gravity = 12.5f
        slot.startScale = 1f
        slot.endScale = 1f
        slot.currentScale = 1f
        slot.alpha = 1f
        slot.hasBounced = false
        slot.pos.copyFrom(worldPos)
        slot.rot.set(Random.nextFloat() * 3f, Random.nextFloat() * 3f, Random.nextFloat() * 3f)
        val rSpeed = 1.8f + Random.nextFloat() * 0.9f
        val uSpeed = 1.4f + Random.nextFloat() * 0.6f
        slot.vel.set(
            rightDir.x * rSpeed + upDir.x * uSpeed,
            rightDir.y * rSpeed + upDir.y * uSpeed,
            rightDir.z * rSpeed + upDir.z * uSpeed
        )
        slot.rotVel.set(18f + Random.nextFloat() * 14f, 14f + Random.nextFloat() * 12f, 20f)
    }

    fun spawnImpact(point: Vec3, normal: Vec3, isBodyHit: Boolean, mythic: Boolean = false) {
        if (isBodyHit) {
            var spawned = 0
            for (i in particles.indices) {
                if (spawned >= 8) break
                val p = particles[i]
                if ((p.kind != ParticleKind.SPARK && p.kind != ParticleKind.BLOOD) || p.active) continue
                p.kind = if (mythic) ParticleKind.SPARK else ParticleKind.BLOOD
                p.isMythic = mythic
                p.active = true
                p.age = 0f
                p.maxAge = 0.28f
                p.gravity = 10f
                p.startScale = 1.25f
                p.endScale = 0.4f
                p.currentScale = 1.2f
                p.alpha = 0.92f
                p.pos.copyFrom(point)
                p.vel.set(
                    normal.x * 2.5f + (Random.nextFloat() - 0.5f) * 4.0f,
                    normal.y * 2.5f + Random.nextFloat() * 3.0f,
                    normal.z * 2.5f + (Random.nextFloat() - 0.5f) * 4.0f
                )
                p.rotVel.set(8f, 8f, 8f)
                spawned++
            }
            return
        }

        spawnBurstSparks(point, normal, if (mythic) 11 else 8, 4.4f, 0.24f, mythic)
        spawnSmokePuff(point, normal, 2, 0.55f, 1.35f)
    }

    fun spawnCrystalFreezeBurst(worldPos: Vec3) {
        tmpMid.set(worldPos.x, worldPos.y + 1.05f, worldPos.z)
        spawnBurstSparks(tmpMid, tmpUp, 12, 3.8f, 0.34f, true)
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
        spawnMuzzleFlash(tmpMid, tmpUp, true)
        spawnBurstSparks(tmpMid, tmpUp, 16, 5.2f, 0.38f, true)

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
        spawnMuzzleFlash(tmpMid, tmpUp, true)
        spawnBurstSparks(tmpMid, tmpUp, 20, 6.4f, 0.42f, true)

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
            val fade = 1f - t
            b.currentScale = b.baseScale * (1f + t * 0.45f)
            b.ringScale = 0.6f + t * 2.8f
            b.alpha = fade
        }

        for (i in tracers.indices) {
            val t = tracers[i]
            if (!t.active) continue
            t.age += dt
            if (t.age >= t.maxAge) {
                t.active = false
            }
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
            p.vel.y -= p.gravity * dt
            p.pos.addScaled(p.vel, dt)

            when (p.kind) {
                ParticleKind.SMOKE -> {
                    p.rot.z += p.rotVel.z * dt
                    p.currentScale = Math3D.lerp(p.startScale, p.endScale, t)
                    p.alpha = (1f - t) * 0.42f
                }
                ParticleKind.SPARK, ParticleKind.BLOOD -> {
                    p.rot.x += p.rotVel.x * dt
                    p.rot.y += p.rotVel.y * dt
                    p.currentScale = Math3D.lerp(p.startScale, p.endScale, t)
                    p.alpha = 1f - t * 0.5f
                }
                ParticleKind.CASING -> {
                    p.rot.x += p.rotVel.x * dt
                    p.rot.y += p.rotVel.y * dt
                    p.rot.z += p.rotVel.z * dt
                    if (p.pos.y < 0.03f) {
                        p.pos.y = 0.03f
                        if (!p.hasBounced) {
                            p.hasBounced = true
                            onCasingBounce?.invoke()
                        }
                        p.vel.y = abs(p.vel.y) * 0.35f
                        p.vel.x *= 0.6f
                        p.vel.z *= 0.6f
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
    }

    fun clear() {
        blasts.forEach { it.active = false }
        tracers.forEach { it.active = false }
        particles.forEach { it.active = false }
        diamondShards.forEach { it.active = false }
    }
}
