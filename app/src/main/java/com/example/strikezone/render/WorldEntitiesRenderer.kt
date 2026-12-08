package com.example.strikezone.render

import android.opengl.GLES30
import com.example.strikezone.engine.BotAgent
import com.example.strikezone.engine.BotDeathStyle
import com.example.strikezone.engine.BotManager
import com.example.strikezone.engine.CasingKind
import com.example.strikezone.engine.GameEngine
import com.example.strikezone.engine.MuzzleBlastStyle
import com.example.strikezone.engine.ParticleKind
import com.example.strikezone.engine.SupplyDropManager
import com.example.strikezone.engine.TracerStyle
import com.example.strikezone.engine.VFXManager
import com.example.strikezone.engine.WeaponMounts
import com.example.strikezone.model.GameMode
import com.example.strikezone.model.LootKind
import com.example.strikezone.model.MeleeId
import com.example.strikezone.model.SkinId
import com.example.strikezone.model.SupplyDropState
import com.example.strikezone.model.Team
import com.example.strikezone.model.WeaponId
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

internal object WorldEntitiesRenderer {
    private val botBodyRoot = FloatArray(16)
    private val botUpperRoot = FloatArray(16)
    private val botWepLocal = FloatArray(16)
    private val botWepRoot = FloatArray(16)
    private val botRightHandIk = FloatArray(3)
    private val botLeftHandIk = FloatArray(3)

    fun drawBotsAndCratesPbr(
        botManager: BotManager,
        supplyDrops: SupplyDropManager,
        selectedSkin: SkinId,
        prims: PrimitiveLibrary,
        tex: TextureStore,
        glbWeapons: Map<WeaponId, GlbWeaponModel>,
        glbMelees: Map<MeleeId, GlbWeaponModel>,
        pbr: PbrProgram,
        shadowProg: ShadowProgram?,
        dc: DrawContext,
        shadowPass: Boolean,
        timeSec: Float
    ) {
        for (i in botManager.bots.indices) {
            drawSingleBot(botManager.bots[i], selectedSkin, prims, tex, glbWeapons, glbMelees, pbr, shadowProg, dc, shadowPass)
        }
        drawSupplyCrates(supplyDrops, prims, tex, pbr, shadowProg, dc, shadowPass)
        if (!shadowPass) {
            drawGroundLoot(supplyDrops, selectedSkin, prims, tex, glbWeapons, pbr, dc, timeSec)
        }
    }

    private fun drawSingleBot(
        bot: BotAgent,
        selectedSkin: SkinId,
        prims: PrimitiveLibrary,
        tex: TextureStore,
        glbWeapons: Map<WeaponId, GlbWeaponModel>,
        glbMelees: Map<MeleeId, GlbWeaponModel>,
        pbr: PbrProgram,
        shadowProg: ShadowProgram?,
        dc: DrawContext,
        shadowPass: Boolean
    ) {
        if (!bot.alive && bot.deathStyle == BotDeathStyle.DIAMOND && bot.crystalStage >= 2) {
            return
        }

        val isFriendly = bot.team == Team.BLUE
        val style = if (isFriendly) {
            OperatorVisualStyle(
                suitTex = tex.multicamBlue,
                vestTex = tex.molleVestBlue,
                headTex = tex.ghostMask,
                helmetR = 0.40f, helmetG = 0.50f, helmetB = 0.62f,
                accentR = 0.26f, accentG = 0.72f, accentB = 1.0f,
                visorR = 0.90f, visorG = 0.96f, visorB = 1.0f,
                hasNvg = true
            )
        } else {
            OperatorVisualStyle(
                suitTex = tex.multicamRed,
                vestTex = tex.molleVestRed,
                headTex = tex.halfMask,
                helmetR = 0.56f, helmetG = 0.32f, helmetB = 0.32f,
                accentR = 1.0f, accentG = 0.28f, accentB = 0.24f,
                visorR = 1.0f, visorG = 0.82f, visorB = 0.72f,
                hasNvg = false
            )
        }

        val freezeAmt = if (!bot.alive && bot.deathStyle == BotDeathStyle.DIAMOND) {
            min(1f, bot.deathElapsed / 0.45f)
        } else 0f

        // Compute body root
        val bodyRoot = botBodyRoot
        Mat4.makeTranslation(bodyRoot, bot.position.x, bot.position.y, bot.position.z)
        Mat4.rotateY(bodyRoot, bot.yaw, dc.tmpMat, dc.scratch)

        val sliding = bot.alive && bot.slideTimer > 0f
        if (!bot.alive) {
            val t = min(1f, bot.deathElapsed / 0.58f)
            val ease = 1f - (1f - t).pow(2.4f)
            val bounce = if (t > 0.7f) sin(((t - 0.7f) / 0.3f) * PI.toFloat()) * 0.065f else 0f
            Mat4.translate(bodyRoot, 0f, 0.14f * ease + bounce, 0f)
            Mat4.applyEulerXYZ(bodyRoot, bot.deathDir * 1.48f * ease, 0f, bot.deathSideRoll * ease, dc.tmpMat, dc.scratch)
        } else if (sliding) {
            Mat4.translate(bodyRoot, 0f, -0.34f, 0f)
            Mat4.rotateX(bodyRoot, -0.78f, dc.tmpMat, dc.scratch)
        } else {
            val bob = abs(sin(bot.walkPhase)) * 0.044f * bot.walkWeight - bot.crouchAmount * 0.04f
            Mat4.translate(bodyRoot, 0f, -bot.crouchAmount * 0.24f + bob, 0f)
        }

        val swingAmt = if (bot.meleeSwingTimer > 0f) sin((bot.meleeSwingTimer / 0.34f) * PI.toFloat()) * 1.15f else 0f
        val recoilAmt = if (bot.alive && !bot.holdingMelee && bot.flashTimer > 0f) {
            min(1f, bot.flashTimer / 0.05f)
        } else 0f
        val reloading = bot.alive && !bot.holdingMelee && bot.reloadTimer > 0f
        val swayX = if (bot.alive && !sliding) sin(bot.walkPhase) * 0.012f * bot.walkWeight else 0f
        val swayY = if (bot.alive && !sliding) abs(cos(bot.walkPhase)) * 0.010f * bot.walkWeight else 0f

        // Build weapon local transform in upperRoot space FIRST so 2-bone IK locks both hands directly onto the grips
        val wepLocal = botWepLocal
        Mat4.identity(wepLocal)

        val useRightIk: Boolean
        val useLeftIk: Boolean

        if (!bot.alive) {
            // Downed: relax weapon loosely along the right side held in right hand, left arm relaxed out
            val dropX = -0.32f
            val dropY = 0.08f
            val dropZ = 0.16f
            Mat4.translate(wepLocal, dropX, dropY, dropZ)
            Mat4.applyEulerXYZ(wepLocal, 0.65f, 0.35f, -0.55f, dc.tmpMat, dc.scratch)
            Mat4.rotateY(wepLocal, PI.toFloat(), dc.tmpMat, dc.scratch)
            if (bot.holdingMelee) {
                val mount = WeaponMounts.MELEE_MOUNTS.getValue(bot.meleeId)
                OperatorRenderer.transformPoint(wepLocal, mount.rightGripPos.x, mount.rightGripPos.y, mount.rightGripPos.z, botRightHandIk)
            } else {
                val mount = WeaponMounts.WEAPON_MOUNTS.getValue(bot.weapon)
                OperatorRenderer.transformPoint(wepLocal, mount.rightGripPos.x, mount.rightGripPos.y, mount.rightGripPos.z, botRightHandIk)
            }
            useRightIk = true
            useLeftIk = false
        } else if (bot.holdingMelee) {
            val isKatana = bot.meleeId == MeleeId.KATANA
            val meleeScale = if (isKatana) 0.85f else 1f
            val baseX = if (isKatana) -0.10f - swingAmt * 0.04f else -0.20f + swingAmt * 0.09f
            val baseY = (if (isKatana) 0.32f else 0.30f) + swayY - swingAmt * 0.07f
            val baseZ = (if (isKatana) 0.30f else 0.31f) + swingAmt * 0.10f
            Mat4.translate(wepLocal, baseX + swayX, baseY, baseZ)
            // Blade local -Z becomes +Z after rotateY(PI); negative rx tilts blade UP and forward at rest, positive rx slashes DOWN & across
            val pitch = -0.78f + swingAmt * 1.48f
            val yaw = 0.16f - swingAmt * 0.58f
            val roll = if (isKatana) -0.34f + swingAmt * 0.32f else -0.22f + swingAmt * 0.28f
            Mat4.applyEulerXYZ(wepLocal, pitch, yaw, roll, dc.tmpMat, dc.scratch)
            Mat4.rotateY(wepLocal, PI.toFloat(), dc.tmpMat, dc.scratch)
            if (meleeScale != 1f) {
                Mat4.scale(wepLocal, meleeScale, meleeScale, meleeScale)
            }

            val mount = WeaponMounts.MELEE_MOUNTS.getValue(bot.meleeId)
            OperatorRenderer.transformPoint(
                wepLocal,
                mount.rightGripPos.x, mount.rightGripPos.y, mount.rightGripPos.z,
                botRightHandIk
            )
            useRightIk = true
            if (isKatana) {
                OperatorRenderer.transformPoint(
                    wepLocal,
                    mount.leftHandRestPos.x, mount.leftHandRestPos.y, mount.leftHandRestPos.z,
                    botLeftHandIk
                )
            } else {
                // Raised tactical left guard hand in front of chest
                botLeftHandIk[0] = 0.16f - swingAmt * 0.05f
                botLeftHandIk[1] = 0.30f + swayY
                botLeftHandIk[2] = 0.28f - swingAmt * 0.06f
            }
            useLeftIk = true
        } else {
            val isPistol = bot.weapon == WeaponId.DEAGLE
            val baseX = when {
                isPistol -> -0.04f
                sliding -> -0.05f
                else -> -0.062f
            }
            val baseY = when {
                reloading -> 0.31f
                sliding -> 0.34f
                isPistol -> 0.365f
                else -> 0.355f
            } + swayY + recoilAmt * 0.012f
            val baseZ = when (bot.weapon) {
                WeaponId.DEAGLE -> 0.39f
                WeaponId.SHOTGUN -> 0.22f
                WeaponId.AKS_TACTICAL -> 0.25f
                WeaponId.AWP -> 0.25f
                WeaponId.P90, WeaponId.MP5 -> 0.28f
                else -> 0.265f
            } - recoilAmt * 0.036f

            Mat4.translate(wepLocal, baseX + swayX, baseY, baseZ)

            val slidePitch = if (sliding) 0.42f else 0f // Keeps barrel roughly level forward during slide lean
            val slideCant = if (sliding) -0.32f else 0f
            val crouchPitch = if (!sliding) -bot.crouchAmount * 0.16f else 0f
            val recoilPitch = -recoilAmt * 0.13f
            val reloadPitch = if (reloading) -0.26f else 0f
            val reloadYaw = if (reloading) -0.28f else 0f
            val reloadRoll = if (reloading) -0.48f else 0f

            Mat4.applyEulerXYZ(
                wepLocal,
                slidePitch + crouchPitch + recoilPitch + reloadPitch,
                reloadYaw,
                slideCant + reloadRoll,
                dc.tmpMat,
                dc.scratch
            )
            Mat4.rotateY(wepLocal, PI.toFloat(), dc.tmpMat, dc.scratch)

            val mount = WeaponMounts.WEAPON_MOUNTS.getValue(bot.weapon)
            OperatorRenderer.transformPoint(
                wepLocal,
                mount.rightGripPos.x, mount.rightGripPos.y, mount.rightGripPos.z,
                botRightHandIk
            )
            if (reloading) {
                // Animate left hand between chest mag pouch and weapon mag well
                val cycle = sin(bot.reloadTimer * 5.2f) * 0.5f + 0.5f
                OperatorRenderer.transformPoint(
                    wepLocal,
                    mount.magRestPos.x, mount.magRestPos.y - 0.03f, mount.magRestPos.z,
                    botLeftHandIk
                )
                val pouchX = 0.04f
                val pouchY = 0.19f
                val pouchZ = 0.21f
                botLeftHandIk[0] = botLeftHandIk[0] * cycle + pouchX * (1f - cycle)
                botLeftHandIk[1] = botLeftHandIk[1] * cycle + pouchY * (1f - cycle)
                botLeftHandIk[2] = botLeftHandIk[2] * cycle + pouchZ * (1f - cycle)
            } else {
                OperatorRenderer.transformPoint(
                    wepLocal,
                    mount.leftHandRestPos.x, mount.leftHandRestPos.y, mount.leftHandRestPos.z,
                    botLeftHandIk
                )
            }
            useRightIk = true
            useLeftIk = true
        }

        val pose = OperatorRenderer.buildCombatBotPose(
            alive = bot.alive,
            sliding = sliding,
            walkPhase = bot.walkPhase,
            walkWeight = bot.walkWeight,
            crouchAmount = bot.crouchAmount,
            holdingMelee = bot.holdingMelee,
            meleeSwingTimer = bot.meleeSwingTimer,
            recoilAmt = recoilAmt,
            rightHandTarget = if (useRightIk) botRightHandIk else null,
            leftHandTarget = if (useLeftIk) botLeftHandIk else null
        )
        val upperRoot = botUpperRoot
        OperatorRenderer.drawOperator(
            bodyRoot = bodyRoot,
            outUpperRoot = upperRoot,
            style = style,
            pose = pose,
            prims = prims,
            tex = tex,
            pbr = pbr,
            shadowProg = shadowProg,
            dc = dc,
            shadowPass = shadowPass,
            freezeAmt = freezeAmt
        )

        // Draw held weapon/melee at the exact upperRoot * wepLocal matrix that the IK hands gripped
        val wepRoot = botWepRoot
        Mat4.multiply(wepRoot, upperRoot, wepLocal, dc.scratch)
        if (bot.holdingMelee) {
            val mGlb = glbMelees[bot.meleeId]?.takeIf { it.isLoaded }
            if (mGlb != null) {
                mGlb.draw(
                    wepRoot, selectedSkin, pbr, dc,
                    crystalFreezeAmt = freezeAmt, shadowPass = shadowPass, shadowProg = shadowProg
                )
            } else {
                val mParts = WeaponBlueprintFactory.meleeParts[bot.meleeId].orEmpty()
                RendererDrawHelpers.drawModelParts(
                    mParts, wepRoot, selectedSkin, prims, tex, pbr, dc,
                    crystalFreezeAmt = freezeAmt, shadowPass = shadowPass, shadowProg = shadowProg
                )
            }
        } else {
            val glb = glbWeapons[bot.weapon]?.takeIf { it.isLoaded }
            if (glb != null) {
                glb.draw(
                    wepRoot, SkinId.MATTE_BLACK, pbr, dc,
                    crystalFreezeAmt = freezeAmt, shadowPass = shadowPass, shadowProg = shadowProg
                )
            } else {
                val wParts = WeaponBlueprintFactory.weaponParts[bot.weapon].orEmpty()
                RendererDrawHelpers.drawModelParts(
                    wParts, wepRoot, SkinId.MATTE_BLACK, prims, tex, pbr, dc,
                    crystalFreezeAmt = freezeAmt, shadowPass = shadowPass, shadowProg = shadowProg
                )
            }
        }
    }

    private fun drawSupplyCrates(
        supplyDrops: SupplyDropManager,
        prims: PrimitiveLibrary,
        tex: TextureStore,
        pbr: PbrProgram,
        shadowProg: ShadowProgram?,
        dc: DrawContext,
        shadowPass: Boolean
    ) {
        for (i in supplyDrops.crates.indices) {
            val c = supplyDrops.crates[i]
            val root = FloatArray(16)
            Mat4.makeTranslation(root, c.position.x, c.position.y, c.position.z)
            Mat4.applyEulerXYZ(root, c.swayX, 0f, c.swayZ, dc.tmpMat, dc.scratch)

            // Crate body
            Mat4.copy(dc.model, root)
            Mat4.translate(dc.model, 0f, 0.45f, 0f)
            Mat4.scale(dc.model, 1.05f, 0.9f, 1.05f)
            if (shadowPass && shadowProg != null) {
                shadowProg.setModel(dc.model)
                prims.get(PrimitiveShape.CHAMFER_CUBE).draw()
            } else {
                Mat4.computeNormalMatrix3x3(dc.normalMat3, dc.model)
                pbr.setObject(dc.model, dc.normalMat3, tex.supplyCrateBody.albedoTexId, tex.supplyCrateBody.pbrTexId, metalness = 0.2f, roughness = 0.72f)
                prims.get(PrimitiveShape.CHAMFER_CUBE).draw()
            }

            // Crate lid hinged open
            Mat4.copy(dc.model, root)
            Mat4.translate(dc.model, 0f, 0.92f, -0.52f)
            Mat4.rotateX(dc.model, -c.openAnim * 1.65f, dc.tmpMat, dc.scratch)
            Mat4.translate(dc.model, 0f, 0.04f, 0.52f)
            Mat4.scale(dc.model, 1.12f, 0.12f, 1.12f)
            if (shadowPass && shadowProg != null) {
                shadowProg.setModel(dc.model)
                prims.get(PrimitiveShape.CHAMFER_CUBE).draw()
            } else {
                Mat4.computeNormalMatrix3x3(dc.normalMat3, dc.model)
                pbr.setObject(dc.model, dc.normalMat3, tex.crateLid.albedoTexId, tex.crateLid.pbrTexId, metalness = 0.45f, roughness = 0.58f)
                prims.get(PrimitiveShape.CHAMFER_CUBE).draw()
            }

            if (c.state == SupplyDropState.FALLING && !shadowPass) {
                // Parachute canopy + 4 cords
                Mat4.copy(dc.model, root)
                Mat4.translate(dc.model, 0f, 3.3f, 0f)
                Mat4.scale(dc.model, 2.7f, 1.1f, 2.7f)
                Mat4.computeNormalMatrix3x3(dc.normalMat3, dc.model)
                pbr.setObject(dc.model, dc.normalMat3, tex.supplyCanopy.albedoTexId, tex.supplyCanopy.pbrTexId, metalness = 0.05f, roughness = 0.85f)
                prims.get(PrimitiveShape.SPHERE).draw()

                for (cx in floatArrayOf(-0.45f, 0.45f)) {
                    for (cz in floatArrayOf(-0.45f, 0.45f)) {
                        Mat4.copy(dc.model, root)
                        Mat4.translate(dc.model, cx * 1.15f, 2.0f, cz * 1.15f)
                        Mat4.applyEulerXYZ(dc.model, -cz * 0.28f, 0f, cx * 0.28f, dc.tmpMat, dc.scratch)
                        Mat4.scale(dc.model, 0.025f, 2.4f, 0.025f)
                        Mat4.computeNormalMatrix3x3(dc.normalMat3, dc.model)
                        pbr.setObject(dc.model, dc.normalMat3, tex.paracordWrap.albedoTexId, tex.paracordWrap.pbrTexId)
                        prims.get(PrimitiveShape.CYLINDER).draw()
                    }
                }
            }
        }
    }

    private fun drawGroundLoot(
        supplyDrops: SupplyDropManager,
        selectedSkin: SkinId,
        prims: PrimitiveLibrary,
        tex: TextureStore,
        glbWeapons: Map<WeaponId, GlbWeaponModel>,
        pbr: PbrProgram,
        dc: DrawContext,
        timeSec: Float
    ) {
        for (i in supplyDrops.lootItems.indices) {
            val item = supplyDrops.lootItems[i]
            val root = FloatArray(16)
            Mat4.makeTranslation(root, item.renderPos.x, item.renderPos.y + item.hoverOffsetY + 0.14f, item.renderPos.z)
            Mat4.rotateY(root, item.spinYaw, dc.tmpMat, dc.scratch)

            when (item.kind) {
                LootKind.MEDKIT -> {
                    Mat4.scale(root, 1.85f, 1.85f, 1.85f)
                    RendererDrawHelpers.drawModelParts(WeaponBlueprintFactory.medkitParts, root, selectedSkin, prims, tex, pbr, dc)
                }
                LootKind.AMMO -> {
                    Mat4.copy(dc.model, root)
                    Mat4.scale(dc.model, 0.34f, 0.24f, 0.22f)
                    Mat4.computeNormalMatrix3x3(dc.normalMat3, dc.model)
                    pbr.setObject(dc.model, dc.normalMat3, tex.crateLid.albedoTexId, tex.crateLid.pbrTexId, metalness = 0.4f, roughness = 0.52f)
                    prims.get(PrimitiveShape.CHAMFER_CUBE).draw()

                    Mat4.copy(dc.model, root)
                    Mat4.translate(dc.model, 0f, 0.02f, 0f)
                    Mat4.scale(dc.model, 0.35f, 0.06f, 0.23f)
                    Mat4.computeNormalMatrix3x3(dc.normalMat3, dc.model)
                    pbr.setObject(dc.model, dc.normalMat3, tex.brass.albedoTexId, tex.brass.pbrTexId, emissiveR = 0.08f, emissiveG = 0.25f, emissiveB = 0.38f, metalness = 0.8f, roughness = 0.28f)
                    prims.get(PrimitiveShape.CUBE).draw()
                }
                LootKind.WEAPON -> {
                    val wId = item.weaponId ?: WeaponId.M4A1
                    val bob = sin(timeSec * 3.5f + item.id) * 0.04f
                    Mat4.translate(root, 0f, bob, 0f)
                    Mat4.scale(root, 1.35f, 1.35f, 1.35f)
                    val glb = glbWeapons[wId]?.takeIf { it.isLoaded }
                    if (glb != null) {
                        glb.draw(root, selectedSkin, pbr, dc)
                    } else {
                        val wParts = WeaponBlueprintFactory.weaponParts[wId].orEmpty()
                        RendererDrawHelpers.drawModelParts(wParts, root, if (wId == WeaponId.AK47_MYTHIC) SkinId.CYBER_NEON else selectedSkin, prims, tex, pbr, dc)
                    }
                }
            }
        }
    }

    fun drawTranslucentVfxAndBadges(
        botManager: BotManager,
        supplyDrops: SupplyDropManager,
        vfx: VFXManager,
        mode: GameMode,
        prims: PrimitiveLibrary,
        tex: TextureStore,
        unlit: UnlitProgram,
        dc: DrawContext,
        qualityTier: Int = 2
    ) {
        GLES30.glEnable(GLES30.GL_BLEND)
        GLES30.glDepthMask(false)
        GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE_MINUS_SRC_ALPHA)

        val quad = prims.get(PrimitiveShape.QUAD)
        val cube = prims.get(PrimitiveShape.CUBE)
        val cyl = prims.get(PrimitiveShape.CYLINDER)
        val oct = prims.get(PrimitiveShape.OCTAHEDRON)
        val ring = prims.get(PrimitiveShape.RING)

        // Contact shadows beneath alive bots & landed crates
        for (i in botManager.bots.indices) {
            val b = botManager.bots[i]
            if (!b.alive) continue
            Mat4.makeTranslation(dc.model, b.position.x, b.position.y + 0.025f, b.position.z)
            Mat4.rotateX(dc.model, -PI.toFloat() * 0.5f, dc.tmpMat, dc.scratch)
            Mat4.scale(dc.model, 0.95f, 0.95f, 1f)
            unlit.setObject(dc.model, tex.shadowBlobTexId, 1f, 1f, 1f, 0.72f)
            quad.draw()
        }

        for (i in supplyDrops.crates.indices) {
            val c = supplyDrops.crates[i]
            Mat4.makeTranslation(dc.model, c.position.x, c.targetGroundY + 0.025f, c.position.z)
            Mat4.rotateX(dc.model, -PI.toFloat() * 0.5f, dc.tmpMat, dc.scratch)
            Mat4.scale(dc.model, 1.4f, 1.4f, 1f)
            unlit.setObject(dc.model, tex.shadowBlobTexId, 1f, 1f, 1f, 0.78f)
            quad.draw()

            if (c.state == SupplyDropState.LANDED) {
                GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE)
                Mat4.makeTranslation(dc.model, c.position.x, c.position.y + 16f, c.position.z)
                Mat4.scale(dc.model, 0.16f * c.flareScale, 32f, 0.16f * c.flareScale)
                unlit.setObject(dc.model, tex.whiteTexId, 0.98f, 0.72f, 0.16f, 0.34f * c.flareScale)
                cyl.draw()
                GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE_MINUS_SRC_ALPHA)
            }
        }

        // Bullet hole impact decals (skipped on LOW, capped on MEDIUM, full 48 on HIGH/ULTRA)
        if (qualityTier >= 1) {
            val maxDecals = if (qualityTier == 1) 16 else vfx.bulletDecals.size
            var drawnDecals = 0
            GLES30.glDisable(GLES30.GL_CULL_FACE)
            for (i in vfx.bulletDecals.indices) {
                val d = vfx.bulletDecals[i]
                if (!d.active) continue
                if (drawnDecals >= maxDecals) break
                drawnDecals++
            val nx = d.normal.x
            val ny = d.normal.y
            val nz = d.normal.z
            // Build tangent basis around surface normal
            val refX = if (abs(ny) > 0.9f) 1f else 0f
            val refY = if (abs(ny) > 0.9f) 0f else 1f
            val refZ = 0f
            var tx = refY * nz - refZ * ny
            var ty = refZ * nx - refX * nz
            var tz = refX * ny - refY * nx
            val tLen = max(1e-4f, hypot(tx, hypot(ty, tz)))
            tx /= tLen; ty /= tLen; tz /= tLen
            val bx = ny * tz - nz * ty
            val by = nz * tx - nx * tz
            val bz = nx * ty - ny * tx

            val cr = cos(d.roll)
            val sr = sin(d.roll)
            val rx = (tx * cr + bx * sr) * d.size
            val ry = (ty * cr + by * sr) * d.size
            val rz = (tz * cr + bz * sr) * d.size
            val ux = (-tx * sr + bx * cr) * d.size
            val uy = (-ty * sr + by * cr) * d.size
            val uz = (-tz * sr + bz * cr) * d.size

            setBasisMatrix(
                dc.model,
                rx, ry, rz,
                ux, uy, uz,
                nx, ny, nz,
                d.pos.x + nx * 0.008f, d.pos.y + ny * 0.008f, d.pos.z + nz * 0.008f
            )
                unlit.setObject(dc.model, tex.bulletHoleTexId, 1f, 1f, 1f, d.alpha)
                quad.draw()
            }
            GLES30.glEnable(GLES30.GL_CULL_FACE)
        }

        // Caliber-accurate shell casings, debris chips, blood streaks & wispy smoke/mist
        for (i in vfx.particles.indices) {
            val p = vfx.particles[i]
            if (!p.active) continue
            when (p.kind) {
                ParticleKind.CASING -> {
                    Mat4.makeTranslation(dc.model, p.pos.x, p.pos.y, p.pos.z)
                    Mat4.applyEulerXYZ(dc.model, p.rot.x, p.rot.y, p.rot.z, dc.tmpMat, dc.scratch)
                    when (p.casingKind) {
                        CasingKind.SHOTGUN_RED -> {
                            // Red plastic 12-gauge hull
                            Mat4.scale(dc.model, 0.020f, 0.056f, 0.020f)
                            unlit.setObject(dc.model, tex.whiteTexId, 0.78f, 0.14f, 0.12f, p.alpha)
                            cyl.draw()
                            // Brass base cap
                            Mat4.makeTranslation(dc.model, p.pos.x, p.pos.y, p.pos.z)
                            Mat4.applyEulerXYZ(dc.model, p.rot.x, p.rot.y, p.rot.z, dc.tmpMat, dc.scratch)
                            Mat4.translate(dc.model, 0f, -0.021f, 0f)
                            Mat4.scale(dc.model, 0.0215f, 0.017f, 0.0215f)
                            unlit.setObject(dc.model, tex.whiteTexId, 0.94f, 0.78f, 0.30f, p.alpha)
                            cyl.draw()
                        }
                        CasingKind.SNIPER_MAGNUM -> {
                            Mat4.scale(dc.model, 0.016f, 0.068f, 0.016f)
                            unlit.setObject(dc.model, tex.whiteTexId, 0.95f, 0.79f, 0.30f, p.alpha)
                            cyl.draw()
                        }
                        CasingKind.STEEL_762 -> {
                            Mat4.scale(dc.model, 0.014f, 0.048f, 0.014f)
                            unlit.setObject(dc.model, tex.whiteTexId, 0.56f, 0.55f, 0.42f, p.alpha)
                            cyl.draw()
                        }
                        CasingKind.SMG_9MM -> {
                            Mat4.scale(dc.model, 0.011f, 0.027f, 0.011f)
                            unlit.setObject(dc.model, tex.whiteTexId, 0.94f, 0.78f, 0.32f, p.alpha)
                            cyl.draw()
                        }
                        CasingKind.HEAVY_50AE -> {
                            Mat4.scale(dc.model, 0.017f, 0.039f, 0.017f)
                            unlit.setObject(dc.model, tex.whiteTexId, 0.96f, 0.80f, 0.34f, p.alpha)
                            cyl.draw()
                        }
                        CasingKind.RIFLE_BRASS -> {
                            Mat4.scale(dc.model, 0.013f, 0.046f, 0.013f)
                            unlit.setObject(dc.model, tex.whiteTexId, 0.93f, 0.76f, 0.28f, p.alpha)
                            cyl.draw()
                        }
                    }
                }
                ParticleKind.DEBRIS -> {
                    if (qualityTier == 0) continue
                    Mat4.makeTranslation(dc.model, p.pos.x, p.pos.y, p.pos.z)
                    Mat4.applyEulerXYZ(dc.model, p.rot.x, p.rot.y, p.rot.z, dc.tmpMat, dc.scratch)
                    val s = p.currentScale
                    Mat4.scale(dc.model, 0.022f * s, 0.014f * s, 0.019f * s)
                    unlit.setObject(dc.model, tex.whiteTexId, p.colorR, p.colorG, p.colorB, p.alpha)
                    cube.draw()
                }
                ParticleKind.BLOOD -> {
                    val vx = p.vel.x
                    val vy = p.vel.y
                    val vz = p.vel.z
                    val horiz = hypot(vx, vz)
                    val spd = hypot(horiz, vy)
                    val yaw = atan2(vx, vz)
                    val pitch = -atan2(vy, max(1e-4f, horiz))
                    val streakLen = max(0.024f, min(0.115f, spd * 0.022f)) * p.currentScale
                    val thick = 0.013f * p.currentScale
                    Mat4.makeTranslation(dc.model, p.pos.x, p.pos.y, p.pos.z)
                    Mat4.rotateY(dc.model, yaw, dc.tmpMat, dc.scratch)
                    Mat4.rotateX(dc.model, pitch, dc.tmpMat, dc.scratch)
                    Mat4.scale(dc.model, thick, thick, streakLen)
                    unlit.setObject(dc.model, tex.whiteTexId, p.colorR, p.colorG, p.colorB, p.alpha)
                    cube.draw()
                }
                ParticleKind.SMOKE, ParticleKind.BLOOD_MIST -> {
                    RendererDrawHelpers.setBillboardMatrix(
                        dc.model, p.pos.x, p.pos.y, p.pos.z,
                        p.currentScale * 0.48f, p.currentScale * 0.48f,
                        dc.camRight, dc.camUp, dc.camFwd, p.rot.z
                    )
                    unlit.setObject(dc.model, tex.smokeTexId, p.colorR, p.colorG, p.colorB, p.alpha)
                    quad.draw()
                }
                ParticleKind.SPARK -> Unit
            }
        }

        // Additive VFX: Velocity-Aligned Cooling Sparks, Dual-Core Traveling Tracers, 3D Multi-Layer Muzzle Blasts
        GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE)

        for (i in vfx.particles.indices) {
            val p = vfx.particles[i]
            if (!p.active || p.kind != ParticleKind.SPARK) continue
            val vx = p.vel.x
            val vy = p.vel.y
            val vz = p.vel.z
            val horiz = hypot(vx, vz)
            val spd = hypot(horiz, vy)
            val yaw = atan2(vx, vz)
            val pitch = -atan2(vy, max(1e-4f, horiz))
            val len = max(0.032f, min(0.24f, spd * 0.026f)) * p.currentScale
            val thick = 0.0085f * p.currentScale
            Mat4.makeTranslation(dc.model, p.pos.x, p.pos.y, p.pos.z)
            Mat4.rotateY(dc.model, yaw, dc.tmpMat, dc.scratch)
            Mat4.rotateX(dc.model, pitch, dc.tmpMat, dc.scratch)
            Mat4.scale(dc.model, thick, thick, len)
            unlit.setObject(dc.model, tex.whiteTexId, p.colorR, p.colorG, p.colorB, min(1f, p.alpha * 1.15f))
            cube.draw()
        }

        for (i in vfx.tracers.indices) {
            val t = vfx.tracers[i]
            if (!t.active) continue
            val dx = t.end.x - t.start.x
            val dy = t.end.y - t.start.y
            val dz = t.end.z - t.start.z
            val len = hypot(dx.toDouble(), hypot(dy.toDouble(), dz.toDouble())).toFloat()
            if (len < 0.05f) continue

            val yaw = atan2(dx, dz)
            val horiz = hypot(dx, dz)
            val pitch = -atan2(dy, max(1e-4f, horiz))
            val lifeFrac = max(0f, min(1f, t.age / max(1e-4f, t.maxAge)))

            // Lingering supersonic white-silver vapor trail (AWP)
            if (t.hasVaporTrail && t.style != TracerStyle.MYTHIC) {
                val vaporFade = (1f - lifeFrac).pow(1.45f) * 0.34f
                val vaporWidth = t.width * (1.25f + lifeFrac * 1.85f)
                val mx = (t.start.x + t.end.x) * 0.5f
                val my = (t.start.y + t.end.y) * 0.5f
                val mz = (t.start.z + t.end.z) * 0.5f
                Mat4.makeTranslation(dc.model, mx, my, mz)
                Mat4.rotateY(dc.model, yaw, dc.tmpMat, dc.scratch)
                Mat4.rotateX(dc.model, pitch, dc.tmpMat, dc.scratch)
                Mat4.scale(dc.model, vaporWidth, vaporWidth, len)
                unlit.setObject(dc.model, tex.whiteTexId, 0.88f, 0.92f, 0.98f, vaporFade)
                cube.draw()
            }

            // Animated traveling bullet streak segment [tailFrac .. headFrac]
            val bulletTravelTime = if (t.hasVaporTrail && t.style != TracerStyle.MYTHIC) 0.095f else t.maxAge
            val travelProg = t.age / max(1e-4f, bulletTravelTime)
            if (travelProg <= 1.08f) {
                val clampedHead = min(1f, travelProg * (1f + t.streakFrac * 0.65f))
                val segFrac = max(0.08f, min(0.85f, t.streakFrac))
                val clampedTail = max(0f, clampedHead - segFrac)
                val segLen = max(0.28f, (clampedHead - clampedTail) * len)
                val midFrac = (clampedHead + clampedTail) * 0.5f
                val mx = t.start.x + dx * midFrac
                val my = t.start.y + dy * midFrac
                val mz = t.start.z + dz * midFrac
                val fade = max(0f, 1f - travelProg * 0.82f)

                // Outer colored glow streak
                Mat4.makeTranslation(dc.model, mx, my, mz)
                Mat4.rotateY(dc.model, yaw, dc.tmpMat, dc.scratch)
                Mat4.rotateX(dc.model, pitch, dc.tmpMat, dc.scratch)
                Mat4.scale(dc.model, t.width, t.width, segLen)
                unlit.setObject(dc.model, tex.whiteTexId, t.r, t.g, t.b, fade * 0.78f)
                cube.draw()

                // Razor-thin white-hot inner core
                Mat4.makeTranslation(dc.model, mx, my, mz)
                Mat4.rotateY(dc.model, yaw, dc.tmpMat, dc.scratch)
                Mat4.rotateX(dc.model, pitch, dc.tmpMat, dc.scratch)
                val coreW = t.width * 0.42f
                Mat4.scale(dc.model, coreW, coreW, segLen * 0.88f)
                unlit.setObject(dc.model, tex.whiteTexId, 1.0f, 0.98f, 0.92f, fade * 0.96f)
                cube.draw()
            }
        }

        for (i in vfx.blasts.indices) {
            val b = vfx.blasts[i]
            if (!b.active) continue
            val fTex = when (b.style) {
                MuzzleBlastStyle.MYTHIC_PLASMA -> tex.mythicFlashTexId
                MuzzleBlastStyle.WIDE_FIREBALL -> tex.muzzleFlashWideTexId
                MuzzleBlastStyle.HEAVY_BRAKE -> tex.muzzleFlashHeavyTexId
                MuzzleBlastStyle.TACTICAL_CROSS, MuzzleBlastStyle.COMPACT_SMG -> tex.muzzleFlashTexId
            }

            // 1. Front organic starburst core billboard
            val coreSize = b.currentScale * 0.34f
            RendererDrawHelpers.setBillboardMatrix(
                dc.model, b.pos.x, b.pos.y, b.pos.z,
                coreSize, coreSize,
                dc.camRight, dc.camUp, dc.camFwd, b.rot.z
            )
            unlit.setObject(dc.model, fTex, b.tintR, b.tintG, b.tintB, b.alpha)
            quad.draw()

            // 2. Crossed 3D axial supersonic flame plumes & compensator side jets (only on real muzzle blasts)
            if (!b.isImpactFlash && b.plumeLength > 0.01f) {
                val fx = b.dir.x
                val fy = b.dir.y
                val fz = b.dir.z
                val refX = if (abs(fy) > 0.9f) 1f else 0f
                val refY = if (abs(fy) > 0.9f) 0f else 1f
                val refZ = 0f
                var rx = fy * refZ - fz * refY
                var ry = fz * refX - fx * refZ
                var rz = fx * refY - fy * refX
                val rLen = max(1e-4f, hypot(rx, hypot(ry, rz)))
                rx /= rLen; ry /= rLen; rz /= rLen
                val ux = ry * fz - rz * fy
                val uy = rz * fx - rx * fz
                val uz = rx * fy - ry * fx

                val rollC = cos(b.rot.z * 0.45f)
                val rollS = sin(b.rot.z * 0.45f)
                val a1x = ux * rollC + rx * rollS
                val a1y = uy * rollC + ry * rollS
                val a1z = uz * rollC + rz * rollS
                val a2x = -ux * rollS + rx * rollC
                val a2y = -uy * rollS + ry * rollC
                val a2z = -uz * rollS + rz * rollC

                val scaleRatio = b.currentScale / max(0.15f, b.baseScale)
                val pLen = b.plumeLength * (0.72f + 0.35f * scaleRatio)
                val pWid = b.plumeWidth * (0.75f + 0.30f * scaleRatio)
                val cx = b.pos.x + fx * (pLen * 0.46f)
                val cy = b.pos.y + fy * (pLen * 0.46f)
                val cz = b.pos.z + fz * (pLen * 0.46f)

                GLES30.glDisable(GLES30.GL_CULL_FACE)
                // Orthogonal axial plume quad #1
                setBasisMatrix(
                    dc.model,
                    fx * pLen, fy * pLen, fz * pLen,
                    a1x * pWid, a1y * pWid, a1z * pWid,
                    a2x, a2y, a2z,
                    cx, cy, cz
                )
                unlit.setObject(dc.model, tex.muzzlePlumeTexId, b.tintR, b.tintG, b.tintB, b.alpha * 0.92f)
                quad.draw()

                // Orthogonal axial plume quad #2
                setBasisMatrix(
                    dc.model,
                    fx * pLen, fy * pLen, fz * pLen,
                    a2x * pWid, a2y * pWid, a2z * pWid,
                    -a1x, -a1y, -a1z,
                    cx, cy, cz
                )
                unlit.setObject(dc.model, tex.muzzlePlumeTexId, b.tintR, b.tintG, b.tintB, b.alpha * 0.88f)
                quad.draw()

                // Compensator horizontal baffle side jets (AK47, AKS, Deagle, AWP)
                if (b.sideJetScale > 0.01f) {
                    val sLen = 0.24f * b.sideJetScale * (0.75f + 0.3f * scaleRatio)
                    val sWid = 0.11f * b.sideJetScale * (0.75f + 0.3f * scaleRatio)
                    val baseOffset = 0.03f
                    for (sign in intArrayOf(-1, 1)) {
                        val sdx = rx * sign
                        val sdy = ry * sign
                        val sdz = rz * sign
                        val jx = b.pos.x + fx * baseOffset + sdx * (sLen * 0.46f)
                        val jy = b.pos.y + fy * baseOffset + sdy * (sLen * 0.46f)
                        val jz = b.pos.z + fz * baseOffset + sdz * (sLen * 0.46f)
                        setBasisMatrix(
                            dc.model,
                            sdx * sLen, sdy * sLen, sdz * sLen,
                            ux * sWid, uy * sWid, uz * sWid,
                            fx, fy, fz,
                            jx, jy, jz
                        )
                        unlit.setObject(dc.model, tex.muzzlePlumeTexId, b.tintR, b.tintG, b.tintB, b.alpha * 0.78f)
                        quad.draw()

                        setBasisMatrix(
                            dc.model,
                            sdx * sLen, sdy * sLen, sdz * sLen,
                            fx * sWid, fy * sWid, fz * sWid,
                            -ux, -uy, -uz,
                            jx, jy, jz
                        )
                        unlit.setObject(dc.model, tex.muzzlePlumeTexId, b.tintR, b.tintG, b.tintB, b.alpha * 0.72f)
                        quad.draw()
                    }
                }
                GLES30.glEnable(GLES30.GL_CULL_FACE)
            }

            // 3. Subtle shockwave pressure ring ONLY for heavy-caliber / mythic blasts
            if (b.hasShockRing) {
                val fyaw = atan2(b.dir.x, b.dir.z)
                val fhoriz = hypot(b.dir.x, b.dir.z)
                val fpitch = -atan2(b.dir.y, max(1e-4f, fhoriz))
                Mat4.makeTranslation(
                    dc.model,
                    b.pos.x + b.dir.x * 0.08f,
                    b.pos.y + b.dir.y * 0.08f,
                    b.pos.z + b.dir.z * 0.08f
                )
                Mat4.rotateY(dc.model, fyaw, dc.tmpMat, dc.scratch)
                Mat4.rotateX(dc.model, fpitch, dc.tmpMat, dc.scratch)
                val rs = 0.14f * b.ringScale
                Mat4.scale(dc.model, rs, rs, rs)
                if (b.isMythic) {
                    unlit.setObject(dc.model, tex.whiteTexId, 0.52f, 0.86f, 1.0f, b.alpha * 0.42f)
                } else {
                    unlit.setObject(dc.model, tex.whiteTexId, b.tintR, b.tintG * 0.9f, b.tintB * 0.8f, b.alpha * 0.28f)
                }
                ring.draw()
            }
        }

        for (i in vfx.diamondShards.indices) {
            val s = vfx.diamondShards[i]
            if (!s.active) continue
            Mat4.makeTranslation(dc.model, s.pos.x, s.pos.y, s.pos.z)
            Mat4.applyEulerXYZ(dc.model, s.rot.x, s.rot.y, s.rot.z, dc.tmpMat, dc.scratch)
            if (s.isSpike) {
                Mat4.scale(dc.model, 0.08f * s.currentScale, 0.24f * s.currentScale, 0.08f * s.currentScale)
            } else {
                Mat4.scale(dc.model, 0.13f * s.currentScale, 0.13f * s.currentScale, 0.13f * s.currentScale)
            }
            when (s.colorVariant) {
                0 -> unlit.setObject(dc.model, tex.whiteTexId, 0.76f * s.emissivePulse, 0.35f * s.emissivePulse, 1.0f, s.alpha)
                1 -> unlit.setObject(dc.model, tex.whiteTexId, 0.28f * s.emissivePulse, 0.92f * s.emissivePulse, 1.0f, s.alpha)
                else -> unlit.setObject(dc.model, tex.whiteTexId, 0.95f * s.emissivePulse, 0.48f * s.emissivePulse, 0.98f, s.alpha)
            }
            oct.draw()
        }

        // Standard Alpha Blend for Bot HP Badges & Floating Crate/Loot Pills
        GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE_MINUS_SRC_ALPHA)
        val isTeamMode = mode == GameMode.TDM || mode == GameMode.KNIVES
        for (i in botManager.bots.indices) {
            val b = botManager.bots[i]
            if (!b.alive) continue
            val d = GameEngine.cameraPos.distanceTo(b.position)
            if (d > 38f) continue
            val isFriendly = isTeamMode && b.team == Team.BLUE
            val badgeTex = tex.getOrUpdateBotBadge(b.id, b.badgeRevision, b.name, b.health, b.maxHealth, isFriendly)
            val by = b.position.y + 2.08f - b.crouchAmount * 0.3f - (if (b.slideTimer > 0f) 0.55f else 0f)
            val s = max(0.85f, min(1.45f, 0.75f + d * 0.025f))
            RendererDrawHelpers.setBillboardMatrix(
                dc.model, b.position.x, by, b.position.z,
                0.96f * s, 0.24f * s,
                dc.camRight, dc.camUp, dc.camFwd
            )
            unlit.setObject(dc.model, badgeTex, 1f, 1f, 1f, 0.96f)
            quad.draw()
        }

        for (i in supplyDrops.crates.indices) {
            val c = supplyDrops.crates[i]
            if (c.state == SupplyDropState.OPENED) continue
            val d = GameEngine.cameraPos.distanceTo(c.position)
            if (d > 28f) continue
            val labelTex = tex.getOrCreateLabelTexture(c.labelText, 0xfff5b82eL)
            RendererDrawHelpers.setBillboardMatrix(
                dc.model, c.position.x, c.position.y + c.labelY, c.position.z,
                1.55f, 0.28f,
                dc.camRight, dc.camUp, dc.camFwd
            )
            unlit.setObject(dc.model, labelTex, 1f, 1f, 1f, 0.96f)
            quad.draw()
        }

        for (i in supplyDrops.lootItems.indices) {
            val l = supplyDrops.lootItems[i]
            val d = GameEngine.cameraPos.distanceTo(l.renderPos)
            if (d > 14f) continue
            val labelTex = tex.getOrCreateLabelTexture(l.labelFa, l.borderColorArgb)
            RendererDrawHelpers.setBillboardMatrix(
                dc.model, l.renderPos.x, l.renderPos.y + l.hoverOffsetY + 0.56f, l.renderPos.z,
                1.25f, 0.22f,
                dc.camRight, dc.camUp, dc.camFwd
            )
            unlit.setObject(dc.model, labelTex, 1f, 1f, 1f, 0.94f)
            quad.draw()
        }

        GLES30.glDepthMask(true)
        GLES30.glDisable(GLES30.GL_BLEND)
    }

    private fun setBasisMatrix(
        m: FloatArray,
        ux: Float, uy: Float, uz: Float,
        vx: Float, vy: Float, vz: Float,
        wx: Float, wy: Float, wz: Float,
        tx: Float, ty: Float, tz: Float
    ) {
        m[0] = ux; m[1] = uy; m[2] = uz; m[3] = 0f
        m[4] = vx; m[5] = vy; m[6] = vz; m[7] = 0f
        m[8] = wx; m[9] = wy; m[10] = wz; m[11] = 0f
        m[12] = tx; m[13] = ty; m[14] = tz; m[15] = 1f
    }
}
