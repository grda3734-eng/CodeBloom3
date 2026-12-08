package com.example.strikezone.engine

import com.example.strikezone.audio.SoundEngine
import com.example.strikezone.model.GameConstants
import com.example.strikezone.model.GameMode
import com.example.strikezone.model.LootKind
import com.example.strikezone.model.SupplyDropRadarMarker
import com.example.strikezone.model.SupplyDropState
import com.example.strikezone.model.WeaponId
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

class SupplyCrate(
    val id: Int,
    val position: Vec3,
    val targetGroundY: Float,
    var state: SupplyDropState = SupplyDropState.FALLING,
    var openAnim: Float = 0f,
    var age: Float = 0f,
    var openedTimer: Float = 0f,
    var swayPhase: Float = 0f,
    var swayX: Float = 0f,
    var swayZ: Float = 0f,
    var flareScale: Float = 1f,
    var labelY: Float = 1.45f,
    val labelText: String = "SUPPLY CRATE • OPEN"
)

class GroundLootItem(
    val id: Int,
    val kind: LootKind,
    val weaponId: WeaponId?,
    val ammoAmount: Int?,
    val healAmount: Float?,
    val labelFa: String,
    val borderColorArgb: Long,
    val startPos: Vec3,
    val position: Vec3,
    val renderPos: Vec3,
    var hopTimer: Float = 0f,
    var age: Float = 0f,
    var spinYaw: Float = 0f,
    var hoverOffsetY: Float = 0.22f
)

sealed class AiSupplyObjective {
    data class CrateObj(val crate: SupplyCrate, val position: Vec3) : AiSupplyObjective()
    data class LootObj(val item: GroundLootItem, val position: Vec3) : AiSupplyObjective()
}

val AMMO_DROP_AMOUNTS: Map<WeaponId, Int> = mapOf(
    WeaponId.M4A1 to 60,
    WeaponId.AK47 to 60,
    WeaponId.AK47_MYTHIC to 76,
    WeaponId.AKS_TACTICAL to 60,
    WeaponId.MP5 to 70,
    WeaponId.P90 to 100,
    WeaponId.SHOTGUN to 16,
    WeaponId.AWP to 15,
    WeaponId.DEAGLE to 21
)

class SupplyDropManager {
    val crates = mutableListOf<SupplyCrate>()
    val lootItems = mutableListOf<GroundLootItem>()

    private var nextDropTimer = 6.0f
    private var seq = 1

    fun reset() {
        crates.clear()
        lootItems.clear()
        nextDropTimer = 6.5f
    }

    fun update(
        dt: Float,
        map: MapBuildResult,
        sound: SoundEngine,
        onAnnounce: ((String) -> Unit)? = null
    ) {
        nextDropTimer -= dt
        var activeUnopened = 0
        for (i in crates.indices) {
            if (crates[i].state != SupplyDropState.OPENED) activeUnopened++
        }

        if (nextDropTimer <= 0f && activeUnopened < 2) {
            spawnAirDrop(map)
            sound.playParachuteDropCue()
            onAnnounce?.invoke("AIR-DROP INCOMING! SUPPLY CRATE PARACHUTING IN")
            nextDropTimer = 24f + Random.nextFloat() * 6f
        }

        for (i in crates.size - 1 downTo 0) {
            val c = crates[i]
            c.age += dt
            when (c.state) {
                SupplyDropState.FALLING -> {
                    c.swayPhase += dt * 1.6f
                    c.position.y -= 5.6f * dt
                    c.swayZ = sin(c.swayPhase) * 0.06f
                    c.swayX = cos(c.swayPhase * 0.85f) * 0.04f
                    if (c.position.y <= c.targetGroundY) {
                        c.position.y = c.targetGroundY
                        c.state = SupplyDropState.LANDED
                        c.swayX = 0f
                        c.swayZ = 0f
                    }
                }
                SupplyDropState.LANDED -> {
                    c.flareScale = 0.55f + sin(c.age * 4.5f) * 0.25f
                    c.labelY = 1.45f + sin(c.age * 2.6f) * 0.06f
                }
                SupplyDropState.OPENED -> {
                    c.openAnim = min(1f, c.openAnim + dt * 4.2f)
                    c.openedTimer += dt
                    if (c.openedTimer > 14f) {
                        crates.removeAt(i)
                    }
                }
            }
        }

        for (i in lootItems.size - 1 downTo 0) {
            val item = lootItems[i]
            item.age += dt
            if (item.hopTimer < 0.45f) {
                item.hopTimer = min(0.45f, item.hopTimer + dt)
                val t = item.hopTimer / 0.45f
                val arcY = sin(t * PI.toFloat()) * 0.95f
                item.renderPos.set(
                    Math3D.lerp(item.startPos.x, item.position.x, t),
                    Math3D.lerp(item.startPos.y, item.position.y, t) + arcY,
                    Math3D.lerp(item.startPos.z, item.position.z, t)
                )
            } else {
                item.renderPos.copyFrom(item.position)
            }
            item.spinYaw += dt * 1.15f
            item.hoverOffsetY = 0.22f + sin(item.age * 3.0f + item.id) * 0.045f

            if (item.age > 75f) {
                lootItems.removeAt(i)
            }
        }
    }

    fun spawnAirDrop(map: MapBuildResult): SupplyCrate {
        val combined = map.waypoints + map.coverPoints
        val candidates = combined.filter { pt ->
            !Math3D.hasOverheadCoverOrObstacle(pt.x, pt.z, map.colliders, 1.35f)
        }
        val pool = candidates.ifEmpty { map.waypoints }
        val basePt = pool[Random.nextInt(pool.size)]
        val x = Math3D.clamp(
            basePt.x + (Random.nextFloat() - 0.5f) * 2.2f,
            map.worldBounds.minX + 3f,
            map.worldBounds.maxX - 3f
        )
        val z = Math3D.clamp(
            basePt.z + (Random.nextFloat() - 0.5f) * 2.2f,
            map.worldBounds.minZ + 3f,
            map.worldBounds.maxZ - 3f
        )
        val groundY = Math3D.sampleSurfaceHeight(x, z, map.colliders, 4.5f)
        val crate = SupplyCrate(
            id = seq++,
            position = Vec3(x, groundY + 38f, z),
            targetGroundY = groundY,
            swayPhase = Random.nextFloat() * 6.28f
        )
        crates.add(crate)
        return crate
    }

    fun openCrate(
        crate: SupplyCrate,
        map: MapBuildResult,
        mode: GameMode,
        playerLoadout: Pair<WeaponId, WeaponId>,
        sound: SoundEngine
    ) {
        if (crate.state == SupplyDropState.OPENED) return
        crate.state = SupplyDropState.OPENED
        sound.playCrateOpen()

        val origin = Vec3(crate.position.x, crate.position.y + 0.6f, crate.position.z)
        val specs = mutableListOf<Pair<LootKind, WeaponId?>>()

        if (mode == GameMode.KNIVES) {
            specs.add(LootKind.MEDKIT to null)
            specs.add(LootKind.MEDKIT to null)
            specs.add(LootKind.MEDKIT to null)
        } else {
            val gunCount = if (Random.nextFloat() < 0.65f) 2 else 1
            for (g in 0 until gunCount) {
                val wId = GameConstants.WEAPON_ORDER[Random.nextInt(GameConstants.WEAPON_ORDER.size)]
                specs.add(LootKind.WEAPON to wId)
            }
            val ammoGun1 = if (Random.nextFloat() < 0.5f) playerLoadout.first else playerLoadout.second
            specs.add(LootKind.AMMO to ammoGun1)
            val ammoGun2 = GameConstants.WEAPON_ORDER[Random.nextInt(GameConstants.WEAPON_ORDER.size)]
            specs.add(LootKind.AMMO to ammoGun2)
            if (Random.nextFloat() < 0.6f) {
                val ammoGun3 = GameConstants.WEAPON_ORDER[Random.nextInt(GameConstants.WEAPON_ORDER.size)]
                specs.add(LootKind.AMMO to ammoGun3)
            }
            specs.add(LootKind.MEDKIT to null)
            if (Random.nextFloat() < 0.45f) {
                specs.add(LootKind.MEDKIT to null)
            }
        }

        val total = specs.size
        specs.forEachIndexed { idx, (kind, weaponId) ->
            val angle = (idx.toFloat() / total.toFloat()) * (PI.toFloat() * 2f) + (Random.nextFloat() - 0.5f) * 0.4f
            val radius = 1.45f + Random.nextFloat() * 0.95f
            val lx = Math3D.clamp(
                crate.position.x + cos(angle) * radius,
                map.worldBounds.minX + 1.4f,
                map.worldBounds.maxX - 1.4f
            )
            val lz = Math3D.clamp(
                crate.position.z + sin(angle) * radius,
                map.worldBounds.minZ + 1.4f,
                map.worldBounds.maxZ - 1.4f
            )
            val ly = Math3D.sampleSurfaceHeight(lx, lz, map.colliders, 4.5f)
            spawnGroundLoot(kind, weaponId, origin, Vec3(lx, ly, lz))
        }
    }

    private fun spawnGroundLoot(
        kind: LootKind,
        weaponId: WeaponId?,
        startPos: Vec3,
        endPos: Vec3
    ) {
        val labelFa: String
        val borderColor: Long
        var ammoAmt: Int? = null
        var healAmt: Float? = null

        if (kind == LootKind.WEAPON && weaponId != null) {
            val cfg = GameConstants.WEAPONS.getValue(weaponId)
            labelFa = "WEAPON: ${cfg.name}"
            borderColor = if (weaponId == WeaponId.AK47_MYTHIC) 0xffe879f9L else 0xfff5b82eL
        } else if (kind == LootKind.AMMO && weaponId != null) {
            val cfg = GameConstants.WEAPONS.getValue(weaponId)
            ammoAmt = AMMO_DROP_AMOUNTS.getValue(weaponId)
            labelFa = "AMMO: ${cfg.name} (+$ammoAmt)"
            borderColor = 0xff38bdf8L
        } else {
            healAmt = GameConstants.MEDKIT_HEAL_AMOUNT
            labelFa = "MEDKIT (+HP)"
            borderColor = 0xff22c55eL
        }

        lootItems.add(
            GroundLootItem(
                id = seq++,
                kind = kind,
                weaponId = weaponId,
                ammoAmount = ammoAmt,
                healAmount = healAmt,
                labelFa = labelFa,
                borderColorArgb = borderColor,
                startPos = startPos.clone(),
                position = endPos.clone(),
                renderPos = startPos.clone()
            )
        )
    }

    fun getNearestUnopenedCrate(pos: Vec3, maxDist: Float): SupplyCrate? {
        var best: SupplyCrate? = null
        var bestD = maxDist * maxDist
        for (i in crates.indices) {
            val c = crates[i]
            if (c.state != SupplyDropState.LANDED) continue
            val dx = c.position.x - pos.x
            val dz = c.position.z - pos.z
            val dSq = dx * dx + dz * dz
            if (dSq < bestD && abs(c.position.y - pos.y) < 2.2f) {
                bestD = dSq
                best = c
            }
        }
        return best
    }

    fun getNearestLoot(pos: Vec3, maxDist: Float): GroundLootItem? {
        var best: GroundLootItem? = null
        var bestD = maxDist * maxDist
        for (i in lootItems.indices) {
            val item = lootItems[i]
            if (item.hopTimer < 0.32f) continue
            val dx = item.position.x - pos.x
            val dz = item.position.z - pos.z
            val dSq = dx * dx + dz * dz
            if (dSq < bestD && abs(item.position.y - pos.y) < 2.0f) {
                bestD = dSq
                best = item
            }
        }
        return best
    }

    fun removeLootItem(item: GroundLootItem) {
        lootItems.remove(item)
    }

    fun getBestAiObjective(
        botPos: Vec3,
        botHealth: Float,
        isKnifeMode: Boolean
    ): AiSupplyObjective? {
        if (botHealth < 74f) {
            var bestMed: GroundLootItem? = null
            var bestDist = 28f
            for (i in lootItems.indices) {
                val item = lootItems[i]
                if (item.kind != LootKind.MEDKIT) continue
                val d = botPos.distanceTo(item.position)
                if (d < bestDist) {
                    bestDist = d
                    bestMed = item
                }
            }
            if (bestMed != null) {
                return AiSupplyObjective.LootObj(bestMed, bestMed.position)
            }
        }

        val crateRange = if (botHealth < 70f) 40f else 25f
        var bestCrate: SupplyCrate? = null
        var bestCrateDist = crateRange
        for (i in crates.indices) {
            val c = crates[i]
            if (c.state != SupplyDropState.LANDED) continue
            val d = botPos.distanceTo(c.position)
            if (d < bestCrateDist) {
                bestCrateDist = d
                bestCrate = c
            }
        }
        if (bestCrate != null) {
            return AiSupplyObjective.CrateObj(bestCrate, bestCrate.position)
        }

        if (!isKnifeMode) {
            var bestLoot: GroundLootItem? = null
            var bestDist = 16f
            for (i in lootItems.indices) {
                val item = lootItems[i]
                if (item.kind == LootKind.MEDKIT && botHealth >= 88f) continue
                val d = botPos.distanceTo(item.position)
                if (d < bestDist) {
                    bestDist = d
                    bestLoot = item
                }
            }
            if (bestLoot != null) {
                return AiSupplyObjective.LootObj(bestLoot, bestLoot.position)
            }
        }

        return null
    }

    fun getRadarMarkers(): List<SupplyDropRadarMarker> {
        val out = ArrayList<SupplyDropRadarMarker>(crates.size)
        for (i in crates.indices) {
            val c = crates[i]
            if (c.state != SupplyDropState.OPENED) {
                out.add(SupplyDropRadarMarker(c.position.x, c.position.z, c.state))
            }
        }
        return out
    }
}
